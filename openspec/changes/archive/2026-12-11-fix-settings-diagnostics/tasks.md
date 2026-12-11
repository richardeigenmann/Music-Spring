# Tasks: Fix Settings Persistence & Add Network Diagnostics

- [ ] **Fix Settings Save Bug**
  - [ ] Update `SettingsScreenModel` to expose a `suspend` save or callback-based `updateBaseUrl` that completes `DataStore` write before navigation.
  - [ ] Update `SettingsScreen.kt` to await save completion before calling `navigator.pop()` and disable the button while saving.
- [ ] **Implement Diagnostic Runner**
  - [ ] Define `DiagnosticStep`, `DiagnosticStatus`, and `DiagnosticReport` models in `commonMain`.
  - [ ] Implement platform network diagnostic helpers (DNS lookup, raw TCP socket connect with timeout, device network/VPN/IP context) in `androidMain` (and stub/actual in `jvmMain` if applicable).
  - [ ] Wire `ApiService.getVersion()` as the final HTTP verification step.
- [ ] **Update Settings UI**
  - [ ] Add **Connect** button alongside **Save** in `SettingsScreen.kt`.
  - [ ] Add the Diagnostics Card with green/red/spinner step indicators and detailed diagnostic text.
- [ ] **Verify**
  - [ ] Build Android APK (`./gradlew :musicandroid:assembleDebug` or relevant task) and verify no compilation errors.
  - [ ] Test saving a new URL, navigating back, and confirming the new URL persists.
  - [ ] Test **Connect** against reachable, refused-port, unreachable/timeout, and invalid-hostname URLs.
