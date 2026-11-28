# HTML Viewer (`p-run-client-html_viewer`)

Offline Android app that opens local HTML — a single file, a folder, or a USB drive — without sending pages to a server.

- No `INTERNET` permission
- Folder / USB browsing keeps CSS, images, and scripts inside the opened tree
- Outside links are blocked
- MIT licensed

Japanese UI. Package id: `com.example.htmlviewer`.

## Requirements

- JDK 17+ (Android Studio JBR is fine)
- Android SDK (`ANDROID_HOME`)
- Device / emulator: API 29+

## Build

```powershell
git clone https://github.com/nagashimah/p-run-client-html_viewer.git
cd p-run-client-html_viewer

# JDK 17+ and Android SDK required
# $env:JAVA_HOME = "<path-to-jdk-17>"
# $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

This repository is self-contained (Gradle version catalog + backup XML live inside the tree). No sibling workspace folders are required.

## Features

- Open one HTML file
- Open a folder and pick from listed HTML pages (opens immediately when only one page exists)
- Open USB storage (pick a volume when several are mounted; returns home if unplugged)
- In-folder CSS / images / scripts
- Back / forward / reload, pinch zoom
- Reopen the last HTML **file** while the read grant remains (folder history is not kept)
- Receive `content://` `text/html` / `application/xhtml+xml` from other apps
- Single-file mode cannot read sibling assets (explained in UI)

## Layout

```text
app/src/main/java/com/example/htmlviewer/
  MainActivity.kt
  ViewerViewModel.kt
  data/      # folder scan, USB, URI helpers
  domain/    # path rules (unit-tested)
  ui/
  web/       # local WebView content bridge
gradle/libs.versions.toml
app/src/main/res/xml/   # backup / data-extraction deny rules
tools/                  # launcher icon helpers
```

## Privacy & security

- HTML is not copied into app storage; chosen URIs are read in place
- Only the last file URI may be remembered in SharedPreferences
- WebView serves via `https://appassets.androidplatform.net/` (no `file://`)
- Cookies, geolocation, and camera/mic requests are rejected
- `allowBackup="false"` with deny-all backup / data-extraction rules

## Icon

Replace `tools/html-viewer.png`, then run:

```powershell
powershell -File tools/apply_user_icon.ps1
```

## Support

Personal project. Issues are welcome; responses are best-effort and there is no SLA.

## License

[MIT](LICENSE)
