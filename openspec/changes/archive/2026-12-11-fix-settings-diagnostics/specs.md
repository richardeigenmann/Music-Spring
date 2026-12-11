# Delta Specs: Settings Persistence & Network Diagnostics

## Requirement: Settings URL Persistence
- **WHEN** the user edits the Backend URL text field and taps **Save**
- **THEN** the app MUST persist the trimmed URL to `SettingsRepository` (`DataStore`) **before** navigating back, so that `ApiService` and `ConnectionManager` immediately use the new URL.

## Requirement: Connect Action in Settings
- **WHEN** the user taps **Connect** on the Settings screen
- **THEN** the app MUST persist the current Backend URL and execute the connection diagnostic pipeline without navigating away from the Settings screen.

## Requirement: Step-by-Step Network Diagnostics
- **WHEN** the diagnostic pipeline runs
- **THEN** the UI MUST display each step with a live status indicator (pending, running, green check on success, red error on failure) and a human-readable diagnostic message:
  - **URL Validation**: Reports invalid scheme/host/port.
  - **DNS Resolution**: Reports resolved IP(s) or "Hostname does not resolve".
  - **TCP Port Check**: Reports connection latency in ms, "Port not listening (Connection refused)", or "Connection timed out (firewall/VPN/routing)".
  - **Backend `/api/version`**: Reports HTTP status, backend version, and latency, or cleartext/HTTP error details.
  - **Device Network Context**: Displays active transport (Wi-Fi/Cellular), VPN status, and local IP if available.
