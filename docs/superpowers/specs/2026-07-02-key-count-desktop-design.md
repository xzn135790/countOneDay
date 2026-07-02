# Key Count Desktop Design

## Goal

Build a Windows 10/11 desktop utility that records how many times each keyboard key is pressed during the current day. The app starts counting after launch, can be hidden to the system tray, and keeps running in the background until the user explicitly exits.

The app only stores key names and aggregate counts. It does not store typed text, key order, active window names, screenshots, or timestamps for individual key presses.

## Platform and Packaging

- Language and project: Java in the existing Maven project.
- UI toolkit: Swing.
- Global keyboard listener: JNA calling the Windows low-level keyboard hook API.
- First deliverable: runnable Maven-built application.
- Packaging target: Windows executable via JDK `jpackage` after the runnable app is working.

## User Experience

The main window contains:

- Current status: counting, paused, or error.
- Current save directory.
- Button to choose a save directory.
- Button to pause or resume counting.
- Button to save immediately.
- Button to exit the application.
- A table showing today's key counts.

Window behavior:

- Launching the executable opens the window and starts counting.
- Clicking the window close button hides the window to the system tray and keeps counting.
- Minimizing the window hides it to the system tray and keeps counting.
- The tray menu provides show window, pause/resume, save now, and exit actions.
- Exiting from the window or tray saves counts before shutdown.

## Data Storage

The default save directory is:

```text
<Desktop>/key-count/
```

If the desktop path cannot be resolved or written, the app falls back to:

```text
<UserHome>/key-count/
```

The user can choose a different save directory from the main window. The selected directory is persisted locally for future launches.

Counts are saved as one CSV file per day:

```text
YYYY-MM-DD.csv
```

CSV format:

```csv
key,count
A,12
Enter,5
Space,30
```

The app saves periodically while running and also saves on exit. A 10-second autosave interval is sufficient for the first version.

## Runtime Behavior

The app keeps an in-memory counter keyed by normalized key names. Each global key press increments the corresponding count if counting is active.

The app checks the current local date while processing input or during autosave. If the date has changed since the last save file, it saves the previous day's counts and starts a fresh counter for the new day.

Pause stops new increments but leaves the listener registered and keeps the app running.

## Error Handling

If global keyboard listening fails to start, the app remains open and shows an error status. The user can still change settings or exit.

If saving fails, the app keeps current counts in memory and shows a save error status. The next manual save or autosave can try again.

If the system tray is unavailable, the close and minimize actions keep the normal window visible instead of hiding it invisibly.

## Components

- `KeyCountApp`: application entry point and startup wiring.
- `MainWindow`: Swing window, buttons, status labels, and counts table.
- `TrayController`: system tray icon and tray menu behavior.
- `KeyboardCounter`: Windows low-level keyboard hook integration and pause/resume state.
- `DailyCountStore`: in-memory counts and day rollover behavior.
- `CsvCountRepository`: CSV read/write for daily files.
- `AppSettings`: selected save directory persistence.

## Tests and Verification

Unit tests should cover:

- Incrementing counts by key name.
- Pause/resume behavior.
- Date rollover behavior.
- CSV save and load behavior.
- Save directory fallback logic where practical.

Manual verification should cover:

- The app launches on Windows 10/11.
- Key presses increment counts while the app is visible.
- Close and minimize hide the window to tray and counting continues.
- Tray show, pause/resume, save now, and exit actions work.
- CSV files are written to the selected directory.
