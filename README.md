# FocusLauncher

An Android home-screen launcher that helps you stay focused by blocking distracting apps and adding intentional friction before you open them.

---

## Screenshots

<!-- Add screenshots below. Example usage:
![Home Screen](screenshots/home.png)
![Focus Session](screenshots/focus.png)
![Friction Dialog](screenshots/friction.png)
![Blocking Screen](screenshots/blocking.png)
-->

_Screenshots coming soon._

---

## Features

### Focus Sessions
Start a timed focus session and select which apps to block for its duration. A persistent foreground service monitors the foreground app and intercepts any attempt to open a blocked app. An optional **Strict Mode** (requires root) disables the blocked apps at the system level so they cannot be launched by any means.

### App Friction
Instead of hard-blocking an app, assign a friction level that forces a moment of intentionality before it opens:

| Friction Type | Behavior |
|---|---|
| None | Opens immediately |
| Confirmation | One-tap confirmation dialog |
| Delay 3s / 5s / 10s | Countdown timer with progress indicator |
| Type Name | Must type the app's name to proceed |
| Breathing | Guided 4-7-8 breathing exercise (4 s in, 7 s hold, 8 s out) |

### Home Screen
- Alphabetical app list with a fast-scroll sidebar
- Search bar to filter apps instantly
- Pin frequently used apps to the top
- Work Profile app detection and labeling
- At-a-glance stats: daily unlock count and screen time

### Blocking Screen
When you attempt to open a blocked app during a focus session, a full-screen overlay appears showing a motivational quote and the remaining session time, then returns you to the home screen.

### Statistics
Tracks daily unlock counts and screen time across sessions. Per-session attempt counts show how often blocked apps were reached for.

### Settings
Configure friction per app and manage all required Android permissions from a single settings screen.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Architecture:** Clean Architecture — Data / Domain / Presentation layers
- **Database:** Room (SQLite) with KSP code generation
- **Navigation:** Navigation Compose
- **Image Loading:** Coil
- **Serialization:** Gson (Room type converters)
- **Min SDK:** 26 (Android 8.0 Oreo)
- **Target SDK:** 36 (Android 15)

---

## Permissions

| Permission | Why it's needed |
|---|---|
| `QUERY_ALL_PACKAGES` | Enumerate all installed apps to display in the launcher |
| `PACKAGE_USAGE_STATS` | Detect which app is in the foreground so focus sessions can intercept blocked apps |
| `SYSTEM_ALERT_WINDOW` | Draw the blocking overlay on top of other apps |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | Keep the focus monitor service running while a session is active |
| `POST_NOTIFICATIONS` | Show a persistent notification while a focus session is running (Android 13+) |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent the system from killing the monitor service during long sessions |

> **Note:** Usage Access (`PACKAGE_USAGE_STATS`) and Draw over other apps (`SYSTEM_ALERT_WINDOW`) must be granted manually through Android Settings — the app will guide you through both.

---

## Building & Running

1. Clone the repository:
   ```bash
   git clone https://github.com/Riichxiong99/FocusLauncher.git
   ```
2. Open the project in **Android Studio Hedgehog (2023.1.1) or later**.
3. Let Gradle sync finish.
4. Run the app on a physical device or emulator running Android 8.0+.
5. On first launch, follow the in-app permission prompts to grant Usage Access and Draw over other apps.

To use **Strict Mode**, the device must be rooted. The app will check for root availability before enabling that option.

---

## Architecture Overview

The project follows Clean Architecture with three layers. The **data layer** (`data/`) owns the Room database, DAOs, entities, and repositories that abstract all persistence. The **domain layer** (`domain/`) holds plain Kotlin models shared across the app. The **presentation layer** (`presentation/`) contains Compose screens and ViewModels organized by feature (home, focus, settings, blocking, friction, stats). A foreground service (`service/FocusMonitorService`) and a utility class (`util/RootUtils`) sit outside these layers as infrastructure components.
