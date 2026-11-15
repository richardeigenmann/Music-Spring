## ADDED Requirements

### Requirement: Connection attempt countdown timer
The system SHALL track and expose the remaining time in seconds during an in-flight backend connection verification attempt with a 45-second timeout.

#### Scenario: Countdown progression during connecting
- **WHEN** a backend reachability check is in progress
- **THEN** the system SHALL provide a live countdown indicating the remaining seconds (from 45 down towards 0) until the timeout completes.

#### Scenario: Countdown reset on completion
- **WHEN** the reachability check completes (either connecting successfully or failing)
- **THEN** the remaining seconds countdown SHALL be cleared or reset.

### Requirement: Interactive connection status tile on dashboard
The system SHALL provide a dashboard tile representing the active connection state with real-time feedback and direct access to connection management actions.

#### Scenario: Online state on dashboard
- **WHEN** the app is connected to the backend
- **THEN** the dashboard tile SHALL display a green cloud icon (`CloudDone`) and indicate "Online".

#### Scenario: Offline state on dashboard
- **WHEN** the app is in local mode or offline
- **THEN** the dashboard tile SHALL display a red cloud icon (`CloudOff`) and indicate "Offline" or "Local Mode".

#### Scenario: Connecting state with animated spinner and countdown
- **WHEN** the app is actively attempting to establish connection to the backend
- **THEN** the dashboard tile SHALL display a spinning progress indicator with the remaining seconds of the 45-second timeout displayed in the center.

#### Scenario: Trigger connection action menu
- **WHEN** the user taps the connection state dashboard tile
- **THEN** the system SHALL open the connection actions menu (allowing manual connect/disconnect, VPN panel launch, or connection settings).
