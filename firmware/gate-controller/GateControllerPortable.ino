/*
 * MOBOT Gate Controller Portable - ESP32-C3 SuperMini
 * Version: 0.1.0-alpha
 *
 * Separate portable gate module; not the Mochi robot firmware.
 * Reuses the donor remote's original RF transmitter and code.
 * Driver outputs are DISABLED by default. Do not enable until the donor
 * button contacts, isolation, driver polarity, pulse timing and GPIO map
 * have been measured and tested.
 *
 * TTP223 long-hold (2 seconds) arms the module for 10 seconds.
 * OPEN/CLOSE/STOP are requested by the authenticated app.
 * STOP has priority. OPEN and CLOSE are interlocked.
 *
 * Board: ESP32C3 Dev Module / matching ESP32-C3 SuperMini
 * Libraries: WiFi, WebServer (from Espressif Arduino core)
 */

#include <WiFi.h>
#include <WebServer.h>
#include <esp_system.h>

// Change these before any field use.
static const char *AP_SSID = "MOBOT-GATE-SETUP";
static const char *AP_PASSWORD = "CHANGE_THIS_AP_PASSWORD";
static const char *API_TOKEN = "CHANGE_THIS_TO_A_UNIQUE_32_CHAR_TOKEN";

// PROVISIONAL GPIO MAPPING ONLY. Verify the exact board revision first.
static constexpr uint8_t PIN_TOUCH = 3; // TTP223 OUT
static constexpr uint8_t PIN_OPEN  = 4; // isolated driver input for donor OPEN
static constexpr uint8_t PIN_CLOSE = 5; // isolated driver input for donor CLOSE
static constexpr uint8_t PIN_STOP  = 6; // isolated driver input for donor STOP

// Keep false until all physical checks are complete.
static constexpr bool GATE_OUTPUTS_ENABLED = false;
static constexpr uint8_t DRIVER_ACTIVE_LEVEL = HIGH; // verify driver polarity
static constexpr uint32_t BUTTON_PULSE_MS = 250;
static constexpr uint32_t PULSE_FAILSAFE_MS = 400;
static constexpr uint32_t TOUCH_HOLD_TO_ARM_MS = 2000;
static constexpr uint32_t ARM_WINDOW_MS = 10000;
static constexpr uint32_t COMMAND_COOLDOWN_MS = 1500;

WebServer server(80);
static const char *HEADER_KEYS[] = {"X-Mobot-Token"};

uint32_t armedUntil = 0;
uint32_t touchStartedAt = 0;
uint32_t lastCommandAt = 0;
uint32_t pulseStartedAt = 0;
bool touchWasHigh = false;
bool touchHoldConsumed = false;
bool pulseActive = false;
int activeOutputPin = -1;
String lastCommand = "NONE";
String lastResult = "boot_safe_outputs_disabled";

static inline bool timeReached(uint32_t now, uint32_t target) {
  return static_cast<int32_t>(now - target) >= 0;
}

bool touchArmed() {
  return armedUntil != 0 && !timeReached(millis(), armedUntil);
}

void setOutputInactive(uint8_t pin) {
  digitalWrite(pin, DRIVER_ACTIVE_LEVEL == HIGH ? LOW : HIGH);
}

void setAllOutputsInactive() {
  setOutputInactive(PIN_OPEN);
  setOutputInactive(PIN_CLOSE);
  setOutputInactive(PIN_STOP);
  pulseActive = false;
  activeOutputPin = -1;
}

void startButtonPulse(uint8_t pin) {
  setAllOutputsInactive();
  digitalWrite(pin, DRIVER_ACTIVE_LEVEL);
  activeOutputPin = pin;
  pulseStartedAt = millis();
  pulseActive = true;
}

void updatePulseFailsafe() {
  if (!pulseActive) return;
  const uint32_t elapsed = millis() - pulseStartedAt;
  if (elapsed >= BUTTON_PULSE_MS || elapsed >= PULSE_FAILSAFE_MS) {
    setOutputInactive(static_cast<uint8_t>(activeOutputPin));
    pulseActive = false;
    activeOutputPin = -1;
  }
}

void updateTouchArm() {
  const bool touched = digitalRead(PIN_TOUCH) == HIGH;
  const uint32_t now = millis();

  if (touched && !touchWasHigh) {
    touchStartedAt = now;
    touchHoldConsumed = false;
  }

  if (touched && !touchHoldConsumed &&
      (now - touchStartedAt >= TOUCH_HOLD_TO_ARM_MS)) {
    armedUntil = now + ARM_WINDOW_MS;
    touchHoldConsumed = true;
    lastResult = "armed_for_10_seconds";
    Serial.println("Touch hold accepted: armed for 10 seconds.");
  }

  if (!touched && touchWasHigh) {
    touchStartedAt = 0;
    touchHoldConsumed = false;
  }
  touchWasHigh = touched;

  if (armedUntil != 0 && timeReached(now, armedUntil)) {
    armedUntil = 0;
    lastResult = "arm_timeout";
  }
}

void addCorsHeaders() {
  server.sendHeader("Access-Control-Allow-Origin", "*");
  server.sendHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
  server.sendHeader("Access-Control-Allow-Headers", "Content-Type, X-Mobot-Token");
  server.sendHeader("Cache-Control", "no-store");
}

void sendJson(int statusCode, const String &body) {
  addCorsHeaders();
  server.send(statusCode, "application/json", body);
}

bool tokenConfigured() {
  const String token = String(API_TOKEN);
  return token.length() >= 32 && token.indexOf("CHANGE_THIS") != 0;
}

bool requestAuthorized() {
  if (!tokenConfigured()) return false;
  return server.header("X-Mobot-Token") == String(API_TOKEN);
}

String extractJsonString(const String &json, const char *key) {
  const String needle = String("\"") + key + "\"";
  const int keyPos = json.indexOf(needle);
  if (keyPos < 0) return "";
  const int colon = json.indexOf(':', keyPos + needle.length());
  if (colon < 0) return "";
  const int firstQuote = json.indexOf('"', colon + 1);
  if (firstQuote < 0) return "";
  const int endQuote = json.indexOf('"', firstQuote + 1);
  if (endQuote < 0) return "";
  return json.substring(firstQuote + 1, endQuote);
}

void handleOptions() {
  addCorsHeaders();
  server.send(204, "text/plain", "");
}

void handleRoot() {
  sendJson(200,
    "{\"device\":\"MOBOT Gate Controller\",\"api\":\"/api/info\",\"version\":\"0.1.0-alpha\"}");
}

void handleInfo() {
  String json = "{";
  json += "\"device\":\"MOBOT Gate Controller Portable\",";
  json += "\"version\":\"0.1.0-alpha\",";
  json += "\"ip\":\"" + WiFi.softAPIP().toString() + "\",";
  json += "\"armed\":" + String(touchArmed() ? "true" : "false") + ",";
  json += "\"outputsEnabled\":" + String(GATE_OUTPUTS_ENABLED ? "true" : "false") + ",";
  json += "\"pulseActive\":" + String(pulseActive ? "true" : "false") + ",";
  json += "\"lastCommand\":\"" + lastCommand + "\",";
  json += "\"lastResult\":\"" + lastResult + "\"";
  json += "}";
  sendJson(200, json);
}

void handleGateCommand() {
  if (!requestAuthorized()) {
    sendJson(tokenConfigured() ? 401 : 503,
      tokenConfigured()
        ? "{\"ok\":false,\"error\":\"unauthorized\"}"
        : "{\"ok\":false,\"error\":\"configure_api_token_first\"}");
    return;
  }

  String command = extractJsonString(server.arg("plain"), "command");
  command.toUpperCase();

  if (command != "OPEN" && command != "CLOSE" && command != "STOP") {
    sendJson(400, "{\"ok\":false,\"error\":\"command_must_be_OPEN_CLOSE_or_STOP\"}");
    return;
  }

  // STOP cancels any pulse and has priority over movement commands.
  if (command == "STOP") {
    setAllOutputsInactive();
  } else if (!touchArmed()) {
    sendJson(423,
      "{\"ok\":false,\"error\":\"touch_arm_required\",\"hint\":\"hold_touch_for_2_seconds\"}");
    return;
  }

  if (!GATE_OUTPUTS_ENABLED) {
    lastCommand = command;
    lastResult = "dry_run_outputs_disabled_no_rf_button_pressed";
    armedUntil = 0;
    sendJson(423,
      "{\"ok\":false,\"mode\":\"dry_run\",\"error\":\"physical_outputs_disabled\","
      "\"detail\":\"No donor remote button was activated\"}");
    return;
  }

  const uint32_t now = millis();
  if (pulseActive && command != "STOP") {
    sendJson(409, "{\"ok\":false,\"error\":\"another_button_pulse_active\"}");
    return;
  }
  if (command != "STOP" && lastCommandAt != 0 &&
      now - lastCommandAt < COMMAND_COOLDOWN_MS) {
    sendJson(429, "{\"ok\":false,\"error\":\"cooldown\"}");
    return;
  }

  const uint8_t pin = command == "OPEN" ? PIN_OPEN :
                      (command == "CLOSE" ? PIN_CLOSE : PIN_STOP);
  startButtonPulse(pin);
  lastCommand = command;
  lastResult = "button_pulse_started";
  lastCommandAt = now;
  armedUntil = 0;

  sendJson(200,
    "{\"ok\":true,\"command\":\"" + command +
    "\",\"result\":\"pulse_started\",\"gatePositionKnown\":false}");
}

void handleNotFound() {
  sendJson(404, "{\"ok\":false,\"error\":\"not_found\"}");
}

void setup() {
  Serial.begin(115200);
  delay(100);

  // Define inactive output level before changing pins to OUTPUT.
  digitalWrite(PIN_OPEN,  DRIVER_ACTIVE_LEVEL == HIGH ? LOW : HIGH);
  digitalWrite(PIN_CLOSE, DRIVER_ACTIVE_LEVEL == HIGH ? LOW : HIGH);
  digitalWrite(PIN_STOP,  DRIVER_ACTIVE_LEVEL == HIGH ? LOW : HIGH);
  pinMode(PIN_OPEN, OUTPUT);
  pinMode(PIN_CLOSE, OUTPUT);
  pinMode(PIN_STOP, OUTPUT);
  setAllOutputsInactive();
  pinMode(PIN_TOUCH, INPUT);

  WiFi.mode(WIFI_AP);
  WiFi.softAP(AP_SSID, AP_PASSWORD, 6, false, 2);

  server.collectHeaders(HEADER_KEYS, 1);
  server.on("/", HTTP_GET, handleRoot);
  server.on("/api/info", HTTP_GET, handleInfo);
  server.on("/api/gate", HTTP_POST, handleGateCommand);
  server.on("/", HTTP_OPTIONS, handleOptions);
  server.on("/api/info", HTTP_OPTIONS, handleOptions);
  server.on("/api/gate", HTTP_OPTIONS, handleOptions);
  server.onNotFound(handleNotFound);
  server.begin();

  Serial.println();
  Serial.println("MOBOT Gate Controller Portable ready.");
  Serial.print("AP SSID: "); Serial.println(AP_SSID);
  Serial.print("AP IP: "); Serial.println(WiFi.softAPIP());
  Serial.println("Physical outputs: DISABLED by default.");
  if (!tokenConfigured()) {
    Serial.println("WARNING: Set a unique API_TOKEN before control requests.");
  }
}

void loop() {
  server.handleClient();
  updateTouchArm();
  updatePulseFailsafe();
  delay(2);
}
