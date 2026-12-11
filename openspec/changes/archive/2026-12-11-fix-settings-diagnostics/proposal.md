# Proposal: Fix Settings Persistence & Add Network Diagnostics

## Problem
1. **Settings Save Bug**: In `SettingsScreen.kt`, tapping **Save** calls `viewModel.updateBaseUrl(baseUrlInput)` (which launches an async coroutine in `screenModelScope`) and immediately calls `navigator.pop()`. Popping the screen disposes `SettingsScreenModel` and cancels `screenModelScope` before `DataStore` finishes writing, causing the new URL to be lost and the app to keep using the old value.
2. **Lack of Connection Feedback & Diagnostics**: The Settings screen has no **Connect** button and no diagnostic feedback. When a connection fails, the user has no visibility into *where* it failed (URL syntax, DNS resolution, TCP port reachability, HTTP `/api/version` response, or local network/VPN state).

## Proposed Solution
1. **Fix Persistence**: Await `settingsRepository.updateBaseUrl(url)` completion (e.g., via a `suspend` call or `NonCancellable` / completion callback before `navigator.pop()`, and ensure `ApiService` / `ConnectionManager` observe the updated URL).
2. **Add Connect Button**: Add a **Connect** button on the Settings screen that saves the URL (if changed) and runs a step-by-step connection & diagnostic check without leaving the screen.
3. **Add Network-Engineer Diagnostic Panel**: Display a live checklist with status indicators (pending, running, green check, red error) and a detailed diagnostic info box covering:
   - **URL Validation**: Scheme (`http`/`https`), host, and port parsing.
   - **DNS Resolution**: Resolved IPv4/IPv6 addresses (or `UnknownHostException` / resolution time).
   - **TCP Socket Connect**: Direct TCP connect to `host:port` with latency in ms, distinguishing `ConnectException` (port not listening / connection refused) vs `SocketTimeoutException` (firewall / VPN / routing drop).
   - **HTTP `/api/version` Check**: HTTP status code, response time, and backend version string (or cleartext HTTP policy error).
   - **Device Network Context**: Active transport (Wi-Fi / Cellular / VPN active) and device local IP.
