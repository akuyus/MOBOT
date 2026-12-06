# MOBOT Gate Controller Portable — Firmware alpha 0.1.0

Separate firmware for the external ESP32-C3 SuperMini keychain module. It is not the Mochi robot firmware.

## Implemented in source
- Wi-Fi SoftAP and HTTP API: GET /api/info and POST /api/gate.
- TTP223 touch hold for 2 seconds arms for 10 seconds.
- OPEN/CLOSE/STOP command parsing.
- STOP priority, movement interlock, cooldown and non-blocking pulse timeout.

## Not ready for real gate operation
- Physical outputs are **disabled by default**: `GATE_OUTPUTS_ENABLED = false`.
- GPIO 3/4/5/6 and PhotoMOS input polarity are placeholders, not a verified wiring diagram.
- Source has not yet been compiled on the actual ESP32-C3 board or hardware-tested.
- Verify the board revision, pin availability, donor remote button contacts, isolation and pulse time before enabling outputs.

## Power and RF rules
- Keep the donor A27 12 V battery installed on the original remote PCB.
- ESP32-C3, TTP223 and PhotoMOS input side use separate regulated power.
- Never connect A27 to ESP32 GPIO or USB-C charger input.
- Do not connect GPIO directly to donor button contacts. Use isolated PhotoMOS/solid-state channels.
- Keep both RF antenna regions clear of metal, battery and perfboard copper.

## Setup
1. Open `GateControllerPortable.ino` with Arduino IDE and select the matching ESP32-C3 SuperMini board target.
2. Change `AP_PASSWORD` to a unique password and `API_TOKEN` to a unique random token of at least 32 characters.
3. Verify and change GPIO constants according to the actual board and driver circuit.
4. Keep outputs disabled while testing the Wi-Fi AP and API.
5. Connect to the module AP; check `http://192.168.4.1/api/info`.
6. Hold the TTP223 sensor for 2 seconds. The arm window lasts 10 seconds.
7. Send POST `/api/gate` with `X-Mobot-Token` and JSON `{"command":"OPEN"}`. With outputs disabled the endpoint intentionally returns `physical_outputs_disabled` and does not press the remote button.

A successful command response only means a request was accepted by the controller, not that the gate physically moved. No gate-position sensor is present.
