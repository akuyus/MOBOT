#pragma once

/*
 * MochiAudioCore.h
 * ESP32-C3 I2S playback for MAX98357A + LittleFS WAV ringtone storage.
 *
 * Supported uploaded WAV: RIFF/PCM, mono, signed 16-bit, 16 kHz.
 * Built-in tones are original synthesized short chimes.
 *
 * I2S:
 *   BCLK GPIO6, LRCLK/WS GPIO7, DIN GPIO10
 * Speaker output is BTL: connect speaker only between MAX98357A OUT+ and OUT-.
 */

#include <Arduino.h>
#include <LittleFS.h>
#include <Preferences.h>
#include <math.h>
#include <driver/i2s_std.h>

class MochiAudioCore {
public:
  static const uint32_t SAMPLE_RATE = 16000;
  static const size_t FRAME_COUNT = 128;
  static const size_t MAX_UPLOAD_BYTES = 420UL * 1024UL;

  bool begin(int bclkPin, int wsPin, int dataPin) {
    prefs.begin("mochiAudio", false);
    volumePercent = constrain(prefs.getUChar("volume", 45), 10, 90);
    fsReady = LittleFS.begin(false);

    i2s_chan_config_t channelConfig =
      I2S_CHANNEL_DEFAULT_CONFIG(I2S_NUM_0, I2S_ROLE_MASTER);
    channelConfig.dma_desc_num = 4;
    channelConfig.dma_frame_num = FRAME_COUNT;

    if (i2s_new_channel(&channelConfig, &tx, nullptr) != ESP_OK) {
      Serial.println("[AUDIO] I2S channel creation failed.");
      return false;
    }

    i2s_std_config_t config{};
    config.clk_cfg = I2S_STD_CLK_DEFAULT_CONFIG(SAMPLE_RATE);
    config.slot_cfg = I2S_STD_PHILIPS_SLOT_DEFAULT_CONFIG(
      I2S_DATA_BIT_WIDTH_16BIT, I2S_SLOT_MODE_STEREO);
    config.gpio_cfg.mclk = I2S_GPIO_UNUSED;
    config.gpio_cfg.bclk = (gpio_num_t)bclkPin;
    config.gpio_cfg.ws = (gpio_num_t)wsPin;
    config.gpio_cfg.dout = (gpio_num_t)dataPin;
    config.gpio_cfg.din = I2S_GPIO_UNUSED;
    config.gpio_cfg.invert_flags.mclk_inv = false;
    config.gpio_cfg.invert_flags.bclk_inv = false;
    config.gpio_cfg.invert_flags.ws_inv = false;

    if (i2s_channel_init_std_mode(tx, &config) != ESP_OK) {
      Serial.println("[AUDIO] I2S standard mode init failed.");
      i2s_del_channel(tx);
      tx = nullptr;
      return false;
    }
    if (i2s_channel_enable(tx) != ESP_OK) {
      Serial.println("[AUDIO] I2S enable failed.");
      i2s_del_channel(tx);
      tx = nullptr;
      return false;
    }

    ready = true;
    Serial.printf("[AUDIO] I2S ready; LittleFS %s.\n", fsReady ? "ready" : "not mounted");
    return true;
  }

  bool available() const { return ready; }
  bool storageAvailable() const { return fsReady; }
  bool playing() const { return active; }
  uint8_t volume() const { return volumePercent; }

  void setVolume(uint8_t value) {
    volumePercent = constrain(value, 10, 90);
    prefs.putUChar("volume", volumePercent);
  }

  bool play(const String &id, bool repeat) {
    if (!ready || id.length() == 0) return false;
    stop();

    this->repeat = repeat;
    if (id == "mochi_bell" || id == "soft_rise" || id == "pixel_pulse") {
      selectedBuiltin = id;
      toneIndex = 0;
      toneSamplesLeft = 0;
      toneGapLeft = 0;
      tonePhase = 0.0f;
      toneFrequency = 0;
      active = true;
      builtin = true;
      return true;
    }

    if (!fsReady || !validUserId(id)) return false;
    String path = "/" + id + ".wav";
    audioFile = LittleFS.open(path, "r");
    if (!audioFile) return false;

    uint32_t offset = 0, length = 0;
    if (!inspectWav(audioFile, offset, length)) {
      audioFile.close();
      return false;
    }
    dataOffset = offset;
    dataLength = length;
    dataRemaining = length;
    activeId = id;
    if (!audioFile.seek(dataOffset)) {
      audioFile.close();
      return false;
    }
    builtin = false;
    active = true;
    return true;
  }

  void stop() {
    active = false;
    builtin = false;
    if (audioFile) audioFile.close();
    dataRemaining = 0;
    activeId = "";
    if (ready && tx) {
      int16_t silence[FRAME_COUNT * 2] = {};
      size_t written = 0;
      i2s_channel_write(tx, silence, sizeof(silence), &written, pdMS_TO_TICKS(3));
    }
  }

  void loop() {
    if (!ready || !active || !tx) return;
    int16_t samples[FRAME_COUNT * 2] = {};
    size_t frames = builtin ? renderBuiltin(samples) : renderFile(samples);
    if (!frames) return;

    size_t written = 0;
    const esp_err_t result = i2s_channel_write(
      tx, samples, frames * 2 * sizeof(int16_t), &written, pdMS_TO_TICKS(8));
    if (result != ESP_OK && result != ESP_ERR_TIMEOUT) {
      Serial.printf("[AUDIO] I2S write error: %d\n", (int)result);
      stop();
    }
  }

  bool beginUpload(const String &filename) {
    uploadFailed = true;
    uploadBytes = 0;
    uploadId = "";
    if (!fsReady) return false;

    String base = filename;
    int slash = base.lastIndexOf('/');
    if (slash >= 0) base = base.substring(slash + 1);
    int dot = base.lastIndexOf('.');
    if (dot < 1 || base.substring(dot + 1).equalsIgnoreCase("wav") == false) return false;
    base = base.substring(0, dot);
    base.toLowerCase();

    String slug;
    for (size_t i = 0; i < base.length() && slug.length() < 18; ++i) {
      char ch = base[i];
      if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) slug += ch;
      else if ((ch == ' ' || ch == '-' || ch == '_') && slug.length() &&
               slug[slug.length() - 1] != '_') slug += '_';
    }
    while (slug.endsWith("_")) slug.remove(slug.length() - 1);
    if (!slug.length()) return false;

    uploadId = "user_" + slug;
    uploadPath = "/.mochi_upload.tmp";
    finalUploadPath = "/" + uploadId + ".wav";
    if (LittleFS.exists(finalUploadPath)) return false;
    if (LittleFS.totalBytes() <= LittleFS.usedBytes() ||
        LittleFS.totalBytes() - LittleFS.usedBytes() < 48UL * 1024UL) return false;

    LittleFS.remove(uploadPath);
    uploadFile = LittleFS.open(uploadPath, "w");
    if (!uploadFile) return false;
    uploadFailed = false;
    return true;
  }

  size_t writeUpload(const uint8_t *data, size_t length) {
    if (uploadFailed || !uploadFile || !data) return 0;
    if (uploadBytes + length > MAX_UPLOAD_BYTES) {
      abortUpload();
      return 0;
    }
    size_t written = uploadFile.write(data, length);
    uploadBytes += written;
    if (written != length) {
      abortUpload();
      return 0;
    }
    return written;
  }

  bool finishUpload() {
    if (uploadFailed || !uploadFile) return false;
    uploadFile.flush();
    uploadFile.close();
    if (!uploadBytes || uploadBytes > MAX_UPLOAD_BYTES) {
      abortUpload();
      return false;
    }

    File check = LittleFS.open(uploadPath, "r");
    uint32_t offset = 0, length = 0;
    bool valid = check && inspectWav(check, offset, length);
    if (check) check.close();
    if (!valid || length > MAX_UPLOAD_BYTES || !LittleFS.rename(uploadPath, finalUploadPath)) {
      LittleFS.remove(uploadPath);
      uploadFailed = true;
      uploadId = "";
      return false;
    }
    uploadFailed = false;
    return true;
  }

  void abortUpload() {
    if (uploadFile) uploadFile.close();
    if (fsReady) LittleFS.remove(uploadPath);
    uploadFailed = true;
    uploadId = "";
    uploadBytes = 0;
  }

  bool renameUserRingtone(const String &id, const String &newName, String &newId) {
    if (!fsReady || !validUserId(id)) return false;
    String slug;
    for (size_t i = 0; i < newName.length() && slug.length() < 18; ++i) {
      char ch = newName[i];
      if (ch >= 'A' && ch <= 'Z') ch = (char)(ch - 'A' + 'a');
      if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) slug += ch;
      else if ((ch == ' ' || ch == '-' || ch == '_') && slug.length() &&
               slug[slug.length() - 1] != '_') slug += '_';
    }
    while (slug.endsWith("_")) slug.remove(slug.length() - 1);
    if (!slug.length()) return false;

    newId = "user_" + slug;
    String oldPath = "/" + id + ".wav";
    String newPath = "/" + newId + ".wav";
    if (!LittleFS.exists(oldPath) || (id != newId && LittleFS.exists(newPath))) return false;
    if (id == newId) return true;
    return LittleFS.rename(oldPath, newPath);
  }

  bool deleteUserRingtone(const String &id) {
    if (!fsReady || !validUserId(id)) return false;
    String path = "/" + id + ".wav";
    if (!LittleFS.exists(path)) return false;
    if (active && !builtin && id == activeId) stop();
    return LittleFS.remove(path);
  }

  bool hasRingtone(const String &id) const {
    if (isBuiltin(id)) return true;
    if (!fsReady || !validUserId(id)) return false;
    return LittleFS.exists("/" + id + ".wav");
  }

  String catalogJson() const {
    String out = String("{\"available\":") + (ready ? "true" : "false")
      + ",\"storageAvailable\":" + (fsReady ? "true" : "false")
      + ",\"maxBytes\":" + String((unsigned long)MAX_UPLOAD_BYTES)
      + ",\"format\":\"WAV PCM 16-bit mono 16000 Hz\",\"items\":["
      + "{\"id\":\"mochi_bell\",\"name\":\"Mochi Bell\",\"builtin\":true},"
      + "{\"id\":\"soft_rise\",\"name\":\"Soft Rise\",\"builtin\":true},"
      + "{\"id\":\"pixel_pulse\",\"name\":\"Pixel Pulse\",\"builtin\":true}";
    bool first = true;
    if (fsReady) {
      File root = LittleFS.open("/");
      if (root && root.isDirectory()) {
        File file = root.openNextFile();
        while (file) {
          String name = String(file.name());
          if (name.startsWith("/")) name.remove(0, 1);
          if (name.endsWith(".wav")) {
            String id = name.substring(0, name.length() - 4);
            if (validUserId(id)) {
              String label = id.substring(5);
              label.replace("_", " ");
              if (!first) out += ",";
              first = false;
              out += "{\"id\":\"" + id + "\",\"name\":\"" + label
                + "\",\"builtin\":false}";
            }
          }
          file.close();
          file = root.openNextFile();
        }
        root.close();
      }
    }
    out += "]}";
    return out;
  }

  const String &lastUploadId() const { return uploadId; }

  static bool isBuiltin(const String &id) {
    return id == "mochi_bell" || id == "soft_rise" || id == "pixel_pulse";
  }

  static bool validUserId(const String &id) {
    if (!id.startsWith("user_") || id.length() < 6 || id.length() > 23) return false;
    for (size_t i = 5; i < id.length(); ++i) {
      char c = id[i];
      if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_')) return false;
    }
    return true;
  }

private:
  struct ToneNote { uint16_t frequency; uint16_t durationMs; uint16_t gapMs; };
  static const uint8_t FRAMES = FRAME_COUNT;
  static const uint16_t VOLUME_MAX = 90;

  static const ToneNote *notesFor(const String &id, uint8_t &count) {
    static const ToneNote bell[] = {
      {784, 180, 35}, {988, 180, 35}, {1175, 320, 100}
    };
    static const ToneNote soft[] = {
      {523, 220, 55}, {659, 220, 55}, {784, 360, 100}
    };
    static const ToneNote pixel[] = {
      {988, 95, 60}, {988, 95, 60}, {1319, 180, 90}, {1047, 260, 120}
    };
    if (id == "soft_rise") { count = sizeof(soft) / sizeof(soft[0]); return soft; }
    if (id == "pixel_pulse") { count = sizeof(pixel) / sizeof(pixel[0]); return pixel; }
    count = sizeof(bell) / sizeof(bell[0]);
    return bell;
  }

  bool inspectWav(File &file, uint32_t &offset, uint32_t &length) {
    if (!file || file.size() < 44) return false;
    file.seek(0);
    uint8_t header[12];
    if (file.read(header, sizeof(header)) != sizeof(header)) return false;
    if (memcmp(header, "RIFF", 4) || memcmp(header + 8, "WAVE", 4)) return false;

    bool fmtFound = false;
    bool dataFound = false;
    uint16_t format = 0, channels = 0, bits = 0, blockAlign = 0;
    uint32_t sampleRate = 0, dataOffsetLocal = 0, dataLength = 0;

    while (file.available()) {
      uint8_t chunk[8];
      if (file.read(chunk, sizeof(chunk)) != sizeof(chunk)) break;
      uint32_t chunkSize = readLe32(chunk + 4);
      uint32_t chunkPos = (uint32_t)file.position();
      if (!memcmp(chunk, "fmt ", 4)) {
        if (chunkSize < 16 || chunkSize > 64) return false;
        uint8_t fmt[64] = {};
        if (file.read(fmt, chunkSize) != chunkSize) return false;
        format = readLe16(fmt);
        channels = readLe16(fmt + 2);
        sampleRate = readLe32(fmt + 4);
        blockAlign = readLe16(fmt + 12);
        bits = readLe16(fmt + 14);
        fmtFound = true;
      } else if (!memcmp(chunk, "data", 4)) {
        dataOffsetLocal = chunkPos;
        dataLength = chunkSize;
        dataFound = true;
        break;
      }
      if (!file.seek(chunkPos + chunkSize + (chunkSize & 1U))) break;
    }

    if (!fmtFound || !dataFound || format != 1 || channels != 1 ||
        bits != 16 || blockAlign != 2 || sampleRate != SAMPLE_RATE ||
        dataLength < 2 || (dataLength & 1U) || dataOffsetLocal + dataLength > file.size()) {
      return false;
    }
    offset = dataOffsetLocal;
    length = dataLength;
    return true;
  }

  static uint16_t readLe16(const uint8_t *p) {
    return (uint16_t)p[0] | ((uint16_t)p[1] << 8);
  }

  static uint32_t readLe32(const uint8_t *p) {
    return (uint32_t)p[0] | ((uint32_t)p[1] << 8) |
      ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24);
  }

  size_t renderFile(int16_t *out) {
    if (!audioFile || !dataRemaining) {
      if (repeat && audioFile && audioFile.seek(dataOffset)) {
        dataRemaining = dataLength;
      } else {
        stop();
        return 0;
      }
    }

    uint8_t raw[FRAME_COUNT * 2];
    size_t wanted = min((uint32_t)sizeof(raw), dataRemaining);
    size_t bytes = audioFile.read(raw, wanted);
    if (!bytes || (bytes & 1U)) {
      stop();
      return 0;
    }
    dataRemaining -= bytes;
    size_t frames = bytes / 2;
    for (size_t i = 0; i < frames; ++i) {
      int16_t sample = (int16_t)((uint16_t)raw[i * 2] |
                        ((uint16_t)raw[i * 2 + 1] << 8));
      sample = (int16_t)((int32_t)sample * volumePercent / VOLUME_MAX);
      out[i * 2] = sample;
      out[i * 2 + 1] = sample;
    }
    if (frames < FRAME_COUNT && dataRemaining == 0 && repeat &&
        audioFile.seek(dataOffset)) {
      dataRemaining = dataLength;
    }
    return frames;
  }

  size_t renderBuiltin(int16_t *out) {
    uint8_t count = 0;
    const ToneNote *notes = notesFor(selectedBuiltin, count);
    size_t produced = 0;
    while (produced < FRAME_COUNT) {
      if (toneSamplesLeft == 0 && toneGapLeft == 0) {
        if (toneIndex >= count) {
          if (!repeat) {
            active = false;
            break;
          }
          toneIndex = 0;
        }
        toneFrequency = notes[toneIndex].frequency;
        toneSamplesLeft = (uint32_t)notes[toneIndex].durationMs * SAMPLE_RATE / 1000UL;
        toneGapNext = (uint32_t)notes[toneIndex].gapMs * SAMPLE_RATE / 1000UL;
        tonePhase = 0.0f;
        ++toneIndex;
      }

      int16_t sample = 0;
      if (toneGapLeft) {
        --toneGapLeft;
      } else if (toneSamplesLeft) {
        const float value = sinf(tonePhase) * (float)volumePercent / 100.0f;
        sample = (int16_t)(value * 12500.0f);
        tonePhase += 6.28318530718f * (float)toneFrequency / (float)SAMPLE_RATE;
        if (tonePhase >= 6.28318530718f) tonePhase -= 6.28318530718f;
        --toneSamplesLeft;
        if (!toneSamplesLeft) toneGapLeft = toneGapNext;
      }
      out[produced * 2] = sample;
      out[produced * 2 + 1] = sample;
      ++produced;
    }
    return produced;
  }

  i2s_chan_handle_t tx = nullptr;
  Preferences prefs;
  File audioFile;
  File uploadFile;
  String uploadPath, finalUploadPath, uploadId;
  String selectedBuiltin;
  String activeId;
  uint32_t dataOffset = 0, dataLength = 0, dataRemaining = 0, uploadBytes = 0;
  uint32_t toneSamplesLeft = 0, toneGapLeft = 0, toneGapNext = 0;
  float tonePhase = 0.0f;
  uint16_t toneFrequency = 0;
  uint8_t volumePercent = 45;
  uint8_t toneIndex = 0;
  bool ready = false;
  bool fsReady = false;
  bool active = false;
  bool builtin = false;
  bool repeat = false;
  bool uploadFailed = true;
};

