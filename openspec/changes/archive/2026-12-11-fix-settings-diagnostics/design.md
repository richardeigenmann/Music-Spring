# Design: Settings Persistence & Network Diagnostics

## 1. Fixing Settings Persistence
- In `SettingsScreenModel`, make `saveBaseUrl(url: String)` a `suspend` function (or launch with `NonCancellable` and invoke an `onSaved` callback on the main thread after `settingsRepository.updateBaseUrl(url.trim())` completes).
- Disable the **Save** button while saving is in progress to prevent double-taps, and only call `navigator.pop()` after the write to `DataStore` has completed.
- Normalize the URL (trim whitespace, strip trailing `/` if needed) before saving.

## 2. Diagnostic Runner Architecture
Create a `ConnectionDiagnostics` (or `NetworkDiagnosticRunner`) in `commonMain` (with `expect`/`actual` or platform-injected helpers for raw TCP socket & DNS lookup on Android):

### Diagnostic Steps (Sequential Pipeline)
Each step emits a `DiagnosticStepResult(name, status: PENDING | RUNNING | SUCCESS | FAILURE, detail: String, latencyMs: Long?)`:

1. **URL Parse**
   - Parse scheme (`http`/`https`), host, and port (defaulting to `80`/`443` if omitted).
   - Fail immediately with clear message if malformed.
2. **Device Network Context** (informational, always runs)
   - Report active network type (Wi-Fi / Cellular), whether a **VPN** is active, and the device's local IPv4 address.
3. **DNS Resolution**
   - If host is an IP literal, mark as `SUCCESS` ("IP literal, no DNS needed").
   - Otherwise resolve via `Dns` / `InetAddress.getAllByName(host)` and report resolved IPs + latency, or `UnknownHostException` ("Hostname does not resolve").
4. **TCP Port Reachability**
   - Open a raw `Socket().connect(InetSocketAddress(ip, port), timeoutMs)` (e.g. 5000ms).
   - `SUCCESS`: "Connected in X ms".
   - `ConnectException`: "Port $port not listening (Connection refused)".
   - `SocketTimeoutException`: "Connection timed out (firewall, VPN, or host unreachable)".
5. **Backend API (`/api/version`)**
   - Perform `GET ${baseUrl}/api/version` via `ApiService` / `HttpClient`.
   - `SUCCESS`: "HTTP 200 — Backend v${version} (${latencyMs} ms)".
   - `UnknownServiceException` (cleartext): "Cleartext HTTP blocked by Android network policy".
   - Other HTTP/Ktor errors: status code or exception message.

## 3. UI Layout (`SettingsScreen.kt`)
- **Backend URL** `OutlinedTextField` + QR scanner icon.
- **Action Row**:
  - **Save** button (saves & pops).
  - **Connect** button (saves URL, triggers diagnostic pipeline, stays on screen).
- **Diagnostics Card**:
  - Header: "Connection Diagnostics" + overall status badge.
  - Checklist rows: Icon (spinner when running, green check when OK, red X when failed) + Step title + concise detail/latency.
  - Summary / Network Context footer (e.g. `Device IP: 192.168.1.30 | Transport: Wi-Fi | VPN: Off`).
