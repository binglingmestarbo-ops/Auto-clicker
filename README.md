# Auto Clicker

A simple white Android auto-clicker with a floating ON/OFF control and adjustable tap interval.

## Build
GitHub Actions builds the debug APK on every push to `main`, or when manually started from Actions. Download the `Auto-Clicker-debug` artifact from a successful run.

## Setup
1. Install the APK.
2. Open Auto Clicker and enable its Accessibility service in Android Settings.
3. Return to the app and tap **Choose tap point**.
4. In the app where you want to click, drag the blue target marker to the desired location and tap the marker to save.
5. Use the floating ON/OFF control to start or stop tapping. Change the interval in the app settings.

The service only taps the one screen coordinate you selected. Keep it OFF whenever you do not want taps.
