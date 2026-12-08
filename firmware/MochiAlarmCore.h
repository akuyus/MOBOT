#pragma once

/*
 * MochiAlarmCore.h
 * RTC DS3231 + weekly/one-shot alarm scheduler + TTP223 stop + vibration output.
 *
 * Wiring target:
 *   DS3231 SDA/SCL -> existing GPIO0/GPIO1 I2C bus
 *   DS3231 INT/SQW -> GPIO3 (active-low, external pull-up to 3V3)
 *   TTP223 OUT     -> GPIO4 (active-high)
 *   Vibration MOSFET gate -> GPIO5 (active-high)
 *
 * No external RTC library is required. The existing Wire and Preferences
 * instances are reused through this small class.
 */

#include <Arduino.h>
#include <Wire.h>
#include <Preferences.h>

class MochiAlarmCore {
public:
  static const uint8_t ALARM_COUNT = 8;

  struct Clock {
    uint16_t year;
    uint8_t month, day, weekday; // weekday: 1=Sunday ... 7=Saturday
    uint8_t hour, minute, second;
    bool valid;
  };

  struct Alarm {
    uint8_t enabled;
    uint8_t hour;
    uint8_t minute;
    uint8_t daysMask;  // bit 0=Sunday ... bit 6=Saturday; 0 means one-shot
    uint8_t vibration;
    uint8_t sound;
    char ringtone[24];
    uint16_t year;     // one-shot date only
    uint8_t month;     // one-shot date only
    uint8_t day;       // one-shot date only
  };

  bool begin(TwoWire &bus, uint8_t intPin, uint8_t touchPin, uint8_t motorPin) {
    wire = &bus;
    pinInt = intPin;
    pinTouch = touchPin;
    pinMotor = motorPin;

    pinMode(pinInt, INPUT_PULLUP);
    pinMode(pinTouch, INPUT_PULLDOWN);
    lastTouch = digitalRead(pinTouch) == HIGH;
    touchArmed = !lastTouch;
    touchChangedAt = millis();
    pinMode(pinMotor, OUTPUT);
    digitalWrite(pinMotor, LOW);

    prefs.begin("mochiAlarm", false);
    memset(alarms, 0, sizeof(alarms));
    if (prefs.getBytesLength("items") == sizeof(alarms)) {
      prefs.getBytes("items", alarms, sizeof(alarms));
    }

    rtcAvailable = probe();
    if (!rtcAvailable) {
      Serial.println("[ALARM] DS3231 tidak terdeteksi; fitur jadwal alarm dinonaktifkan.");
      return false;
    }

    armedId = (int8_t)prefs.getChar("armed", -1);
    if (armedId < -1 || armedId >= (int8_t)ALARM_COUNT) armedId = -1;

    // Setelah reset/deep-sleep, A1F tetap tersimpan di DS3231 sampai dibersihkan.
    processRtcFlag();
    if (!alarmActive) scheduleNext();
    return true;
  }

  bool available() const { return rtcAvailable; }
  bool active() const { return alarmActive; }
  int activeId() const { return activeAlarmId; }
  int armedAlarmId() const { return armedId; }
  bool touchReady() const { return digitalRead(pinTouch) == HIGH; }

  bool getClock(Clock &out) {
    uint8_t r[7];
    if (!rtcAvailable || !readRegs(0x00, r, sizeof(r))) return false;

    uint8_t status = 0;
    if (!readReg(0x0F, status)) return false;
    const bool oscillatorStopped = (r[0] & 0x80) || (status & 0x80);

    out.second = fromBcd(r[0] & 0x7F);
    out.minute = fromBcd(r[1] & 0x7F);
    if (r[2] & 0x40) { // DS3231 12-hour mode
      uint8_t h12 = fromBcd(r[2] & 0x1F);
      out.hour = (uint8_t)(h12 % 12 + ((r[2] & 0x20) ? 12 : 0));
    } else {
      out.hour = fromBcd(r[2] & 0x3F);
    }
    out.weekday = fromBcd(r[3] & 0x07);
    out.day = fromBcd(r[4] & 0x3F);
    out.month = fromBcd(r[5] & 0x1F);
    out.year = (uint16_t)(2000 + fromBcd(r[6]));
    if (r[5] & 0x80) out.year += 100;

    out.valid = !oscillatorStopped &&
      out.second < 60 && out.minute < 60 && out.hour < 24 &&
      out.weekday >= 1 && out.weekday <= 7 &&
      validDate(out.year, out.month, out.day);
    return true;
  }

  bool setClock(uint16_t year, uint8_t month, uint8_t day,
                uint8_t hour, uint8_t minute, uint8_t second) {
    if (!rtcAvailable || year < 2000 || year > 2199 ||
        !validDate(year, month, day) ||
        hour > 23 || minute > 59 || second > 59) return false;

    const int64_t serial = daysFromCivil(year, month, day);
    uint8_t weekday = weekdayFromSerial(serial);
    uint8_t r[7] = {
      toBcd(second), toBcd(minute), toBcd(hour), toBcd(weekday),
      toBcd(day), (uint8_t)(toBcd(month) | (year >= 2100 ? 0x80 : 0)),
      toBcd((uint8_t)(year % 100))
    };
    if (!writeRegs(0x00, r, sizeof(r))) return false;

    uint8_t status = 0;
    if (readReg(0x0F, status)) writeReg(0x0F, (uint8_t)(status & ~0x80));
    scheduleNext();
    return true;
  }

  bool getAlarm(uint8_t id, Alarm &out) const {
    if (id >= ALARM_COUNT) return false;
    out = alarms[id];
    return true;
  }

  bool saveAlarm(uint8_t id, const Alarm &entry) {
    if (!rtcAvailable || id >= ALARM_COUNT ||
        entry.enabled > 1 || entry.hour > 23 || entry.minute > 59 ||
        entry.daysMask > 0x7F || entry.vibration > 1 || entry.sound > 1) return false;

    if (entry.enabled && !entry.vibration && !entry.sound) return false;
    if (entry.sound && !validRingtone(entry.ringtone)) return false;
    if (entry.enabled) {
      Clock clock{};
      if (!getClock(clock) || !clock.valid) return false; // jangan simpan alarm aktif tanpa jam RTC valid
    }
    if (entry.enabled && entry.daysMask == 0 &&
        !validDate(entry.year, entry.month, entry.day)) return false;

    alarms[id] = entry;
    persist();
    if (!alarmActive) scheduleNext();
    return true;
  }

  bool deleteAlarm(uint8_t id) {
    if (id >= ALARM_COUNT) return false;
    memset(&alarms[id], 0, sizeof(Alarm));
    persist();
    if (activeAlarmId == (int8_t)id) stop();
    else if (!alarmActive) scheduleNext();
    return true;
  }

  void stop() {
    alarmActive = false;
    activeAlarmId = -1;
    motorOn = false;
    digitalWrite(pinMotor, LOW);
    lastTouch = digitalRead(pinTouch) == HIGH;
    touchArmed = !lastTouch;
    touchChangedAt = millis();
    if (rtcAvailable) scheduleNext();
  }

  void loop(uint32_t now) {
    if (!rtcAvailable) return;

    processRtcFlag();

    const bool touch = (digitalRead(pinTouch) == HIGH);
    if (touch != lastTouch) {
      lastTouch = touch;
      touchChangedAt = now;
      if (!touch) touchArmed = true; // arm only after the sensor has returned to idle
    } else if (alarmActive && touch && touchArmed &&
               (uint32_t)(now - touchChangedAt) >= 35) {
      stop();
    }

    if (!alarmActive || activeAlarmId < 0 || activeAlarmId >= (int8_t)ALARM_COUNT || !alarms[activeAlarmId].vibration) {
      if (motorOn) {
        motorOn = false;
        digitalWrite(pinMotor, LOW);
      }
      return;
    }

    if ((int32_t)(now - nextMotorChange) >= 0) {
      motorOn = !motorOn;
      digitalWrite(pinMotor, motorOn ? HIGH : LOW);
      nextMotorChange = now + (motorOn ? 320UL : 680UL);
    }
  }

  bool scheduleNext() {
    if (!rtcAvailable || alarmActive) return false;

    Clock c{};
    if (!getClock(c) || !c.valid) {
      disableAlarm1();
      armedId = -1;
      prefs.putChar("armed", armedId);
      return false;
    }

    const int64_t nowEpoch = epochSeconds(c);
    const int64_t today = daysFromCivil(c.year, c.month, c.day);
    int64_t bestEpoch = INT64_MAX;
    int bestId = -1;
    int bestWeekday = -1;
    bool expiredOneShot = false;

    for (uint8_t id = 0; id < ALARM_COUNT; ++id) {
      const Alarm &a = alarms[id];
      if (!a.enabled) continue;

      if (a.daysMask == 0) {
        if (!validDate(a.year, a.month, a.day)) continue;
        const int64_t targetDay = daysFromCivil(a.year, a.month, a.day);
        const int64_t candidate = targetDay * 86400LL +
          (int64_t)a.hour * 3600LL + (int64_t)a.minute * 60LL;
        if (candidate > nowEpoch && candidate < bestEpoch) {
          bestEpoch = candidate;
          bestId = id;
          bestWeekday = weekdayFromSerial(targetDay);
        } else if (candidate <= nowEpoch) {
          alarms[id].enabled = 0;
          expiredOneShot = true;
        }
        continue;
      }

      for (int delta = 0; delta <= 7; ++delta) {
        const int64_t targetDay = today + delta;
        const uint8_t weekday = weekdayFromSerial(targetDay);
        const uint8_t bit = (uint8_t)(1U << (weekday - 1));
        if (!(a.daysMask & bit)) continue;

        const int64_t candidate = targetDay * 86400LL +
          (int64_t)a.hour * 3600LL + (int64_t)a.minute * 60LL;
        if (candidate > nowEpoch && candidate < bestEpoch) {
          bestEpoch = candidate;
          bestId = id;
          bestWeekday = weekday;
        }
      }
    }

    if (expiredOneShot) persist();

    if (bestId < 0 || bestWeekday < 1 || bestWeekday > 7) {
      disableAlarm1();
      armedId = -1;
      prefs.putChar("armed", armedId);
      return false;
    }

    const Alarm &nextAlarm = alarms[bestId];
    const uint8_t dayMatch = nextAlarm.daysMask
      ? (uint8_t)(0x40 | toBcd((uint8_t)bestWeekday)) // DY/DT=1: match weekday
      : toBcd(nextAlarm.day);                         // DY/DT=0: one-shot matches calendar date
    uint8_t regs[4] = {
      toBcd(0),
      toBcd(nextAlarm.minute),
      toBcd(nextAlarm.hour),
      dayMatch
    };
    if (!writeRegs(0x07, regs, sizeof(regs))) return false;

    uint8_t status = 0, control = 0;
    if (!readReg(0x0F, status) || !readReg(0x0E, control)) return false;
    writeReg(0x0F, (uint8_t)(status & ~0x03));       // clear A1F and A2F
    control = (uint8_t)((control | 0x05) & ~0x02);  // INTCN=1, A1IE=1, A2IE=0
    if (!writeReg(0x0E, control)) return false;

    armedId = (int8_t)bestId;
    prefs.putChar("armed", armedId);
    return true;
  }

private:
  TwoWire *wire = nullptr;
  Preferences prefs;
  Alarm alarms[ALARM_COUNT]{};
  uint8_t pinInt = 3, pinTouch = 4, pinMotor = 5;
  bool rtcAvailable = false;
  bool alarmActive = false;
  bool motorOn = false;
  bool lastTouch = false;
  bool touchArmed = false;
  int8_t armedId = -1;
  int8_t activeAlarmId = -1;
  uint32_t nextMotorChange = 0;
  uint32_t touchChangedAt = 0;

  static const uint8_t ADDRESS = 0x68;

  static bool validRingtone(const char *id) {
    if (!id || !*id) return false;
    if (!strcmp(id, "mochi_bell") || !strcmp(id, "soft_rise") ||
        !strcmp(id, "pixel_pulse")) return true;
    const size_t length = strlen(id);
    if (length < 6 || length > 23 || strncmp(id, "user_", 5)) return false;
    for (size_t i = 5; i < length; ++i) {
      const char c = id[i];
      if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_')) return false;
    }
    return true;
  }

  bool probe() {
    wire->beginTransmission(ADDRESS);
    return wire->endTransmission() == 0;
  }

  bool readReg(uint8_t reg, uint8_t &value) {
    return readRegs(reg, &value, 1);
  }

  bool writeReg(uint8_t reg, uint8_t value) {
    return writeRegs(reg, &value, 1);
  }

  bool readRegs(uint8_t reg, uint8_t *values, size_t length) {
    wire->beginTransmission(ADDRESS);
    wire->write(reg);
    if (wire->endTransmission(false) != 0) return false;
    const size_t received = wire->requestFrom((uint8_t)ADDRESS, (uint8_t)length);
    if (received != length) return false;
    for (size_t i = 0; i < length; ++i) values[i] = (uint8_t)wire->read();
    return true;
  }

  bool writeRegs(uint8_t reg, const uint8_t *values, size_t length) {
    wire->beginTransmission(ADDRESS);
    wire->write(reg);
    for (size_t i = 0; i < length; ++i) wire->write(values[i]);
    return wire->endTransmission() == 0;
  }

  void processRtcFlag() {
    if (digitalRead(pinInt) != LOW) return;
    uint8_t status = 0;
    if (!readReg(0x0F, status) || !(status & 0x01)) return;

    writeReg(0x0F, (uint8_t)(status & ~0x01));
    const int8_t firedId = armedId;
    armedId = -1;
    prefs.putChar("armed", armedId);

    if (firedId < 0 || firedId >= (int8_t)ALARM_COUNT || !alarms[firedId].enabled) {
      // Ignore stale hardware flags without a matching persisted alarm slot.
      scheduleNext();
      return;
    }

    if (firedId >= 0 && firedId < (int8_t)ALARM_COUNT && alarms[firedId].enabled) {
      const Alarm &fired = alarms[firedId];
      if (fired.daysMask == 0) {
        // DS3231 Alarm1 can match day-of-month, but not month/year.
        // Ignore the monthly false match until the full one-shot date matches.
        Clock now{};
        if (!getClock(now) || !now.valid ||
            now.year != fired.year || now.month != fired.month || now.day != fired.day) {
          scheduleNext();
          return;
        }
      }
      activeAlarmId = firedId;
      alarmActive = true;
      motorOn = false;
      nextMotorChange = millis();
      if (fired.daysMask == 0) {
        alarms[firedId].enabled = 0; // one-shot alarms are consumed only on the exact full date
        persist();
      }
    }

    scheduleNextAfterFire();
  }

  void scheduleNextAfterFire() {
    // Temporarily permit scheduler while current alarm is active.
    const bool wasActive = alarmActive;
    alarmActive = false;
    scheduleNext();
    alarmActive = wasActive;
  }

  void disableAlarm1() {
    uint8_t control = 0;
    if (readReg(0x0E, control)) writeReg(0x0E, (uint8_t)(control & ~0x01));
    uint8_t status = 0;
    if (readReg(0x0F, status)) writeReg(0x0F, (uint8_t)(status & ~0x01));
  }

  void persist() {
    prefs.putBytes("items", alarms, sizeof(alarms));
  }

  static uint8_t toBcd(uint8_t value) {
    return (uint8_t)(((value / 10) << 4) | (value % 10));
  }

  static uint8_t fromBcd(uint8_t value) {
    return (uint8_t)(((value >> 4) * 10) + (value & 0x0F));
  }

  static bool leapYear(uint16_t y) {
    return (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0);
  }

  static uint8_t monthDays(uint16_t y, uint8_t m) {
    static const uint8_t days[] = {31,28,31,30,31,30,31,31,30,31,30,31};
    if (m < 1 || m > 12) return 0;
    return (uint8_t)(days[m - 1] + ((m == 2 && leapYear(y)) ? 1 : 0));
  }

  static bool validDate(uint16_t y, uint8_t m, uint8_t d) {
    return y >= 2000 && y <= 2199 && m >= 1 && m <= 12 &&
      d >= 1 && d <= monthDays(y, m);
  }

  static int64_t daysFromCivil(int y, unsigned m, unsigned d) {
    y -= (m <= 2);
    const int era = (y >= 0 ? y : y - 399) / 400;
    const unsigned yoe = (unsigned)(y - era * 400);
    const unsigned mp = (m > 2) ? (m - 3) : (m + 9);
    const unsigned doy = (153 * mp + 2) / 5 + d - 1;
    const unsigned doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    return (int64_t)era * 146097 + (int64_t)doe - 719468;
  }

  static uint8_t weekdayFromSerial(int64_t serial) {
    int v = (int)((serial + 4) % 7); // 1970-01-01 was Thursday; Sunday=0
    if (v < 0) v += 7;
    return (uint8_t)(v + 1);
  }

  static int64_t epochSeconds(const Clock &c) {
    return daysFromCivil(c.year, c.month, c.day) * 86400LL +
      (int64_t)c.hour * 3600LL + (int64_t)c.minute * 60LL + c.second;
  }
};

