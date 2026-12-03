# BSB

Independent Android web browser project.

## Main features in this first version
- WebView browser with address/search field and selectable search provider list.
- 26 search provider entries grouped by East Asia, America, Europe, Australia and Iran.
- Back and Forward controls at the upper-left; address bar and tab strip beneath.
- Two compact bottom toolbars: Send, File, Past, Select All, Copy, Setup, Up, Down, Edit Page and Full Screen.
- WebView pinch zoom and Setup page zoom choices from 50% to 100%.
- Text size, desktop/mobile mode, User-Agent presets (Android, Windows, macOS, iPhone, iPad), custom User-Agent, JavaScript and image toggles.
- Last open web tabs are saved locally and can be restored.
- Downloads are handed to Android DownloadManager.
- External `tel:`, `sms:` and `mailto:` links are handed to Android apps; BSB does not read SMS messages or retrieve one-time passwords.
- Custom BSB launcher icon.

## Build
The GitHub Actions workflow builds `app-debug.apk` using JDK 17 and Gradle 8.9, then uploads it as the `BSB-debug-apk` artifact.

Java and Kotlin JVM targets are both set to 17.

## Layout rule
All project directories are at most three levels below the project root. The main Kotlin source is deliberately kept shallow at `app/src/MainActivity.kt`.
