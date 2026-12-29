# VOLT

**Volume-Operated Listening Tool.** An Android app for driving: music and spoken notifications, controlled with the volume buttons so your phone can stay in your pocket.

> A casual project, version 0.9.8, still being tested. First made for a Samsung phone with wireless earbuds; setup now also covers other brands. The app itself is in Indonesian.

<p>
  <img src="docs/design/home-dark.png" width="200" alt="VOLT home screen">
  <img src="docs/design/chat.png" width="200" alt="Message list">
  <img src="docs/design/reading.png" width="200" alt="A message being read aloud">
  <img src="docs/design/setup-5.png" width="200" alt="Voice options">
</p>

These are design mockups with sample data, not phone screenshots. Some details differ in the app.

## Features

- **Volume buttons as controls.** Change songs, adjust the volume, repeat or skip messages. The gestures can be changed in settings.
- **Notifications read aloud** with Indonesian text-to-speech, only from the apps you choose. Read the name and message, or just the name. Voice and speed are adjustable.
- **Reads chat shorthand naturally.** "gk jd dtg" is spoken as "nggak jadi datang". The text on screen does not change.
- **Reads only to earphones or a headset.** With none connected, messages go to the Chat list without being read.
- **Respects Do Not Disturb** and silent notifications, and waits until a phone call ends.
- **Starts automatically** when your chosen earbuds connect, and stops after they disconnect.
- **One home screen** with the time, earbud battery, cards for YT Music, Spotify and Chat, and shortcuts to WhatsApp, Discord, Maps and Phone. Dark and light themes.
- **Earbud warning.** Guesses from jumps in the battery level that the other earbud has turned on. It is an estimate and can be wrong.

## Volume buttons

Default settings:

| While | Gesture | Result |
|---|---|---|
| Playing music | Press | Adjust volume |
| Playing music | Double press up / down | Next / previous song |
| Playing music | Hold | Keep changing the volume |
| Reading a message | Press up | Repeat the message |
| Reading a message | Press down | Next message |
| Reading a message | Hold down | Stop all messages |

## Status

Not confirmed on a phone yet:

- double press with the screen off
- reading real chat messages
- the autostart shortcuts for each brand; if one does not open, setup opens the app info page instead

Known limits:

- Android reports one battery level for the pair of earbuds, not left and right. Some phones may not report it at all.
- If the phone does not pass volume buttons to the app, VOLT uses a fallback that cannot tell a double press from a hold.
- Samsung's speech engine may refuse other apps. VOLT then uses Google's.

## Install

Requires Android 8.0 (API 26) or newer.

1. Download the APK from [Releases](https://github.com/Loeis17/VOLT/releases/latest) and open it on your phone. Allow installs from this source if asked.
2. Follow the setup: permissions, earbuds, a step for your phone's brand if it needs one, apps, voice, then button practice.
3. If notification access is blocked as a "restricted setting", open the app info page, tap the three dots at the top right, and allow restricted settings. On some phones the option is at the bottom of the page.
4. On Samsung: if its Driving mode also reads notifications aloud, turn that off so messages are not read twice.
5. On Xiaomi, Redmi, POCO, OPPO, realme, OnePlus, vivo, Huawei, Honor, Infinix, Tecno, and itel: turn on autostart for VOLT. Setup shows the way. Without it the phone may stop VOLT while the screen is off.

## Permissions and privacy

| Permission | Used for |
|---|---|
| Notification access | Reading messages and recognizing the current song |
| Bluetooth | Knowing when the earbuds connect and reading their battery level |
| Background activity | Working while the screen is off |
| Notifications | Showing the driving mode status |

The app does not request internet access. Message contents stay in memory only while driving mode is on. They are not saved or written to the test log.

## Build

No Gradle and no external libraries. You need Bash, a JDK, `aapt`, `dalvik-exchange`, `zipalign`, `apksigner`, and `android.jar` for API 34.

```bash
cd app
export ANDROID_JAR=/path/to/android.jar
export KS_PASS=your-key-password
./build.sh
```

The result is `app/build/volt.apk`.

The signing key is not in this repo. If `uji.keystore` does not exist, the script creates a new one using `KS_PASS`. An APK signed with a different key cannot update an installed copy, so uninstall the old one first.

`build.sh` also runs the button gesture tests (`test/GestureTest.java`), the chat text tests (`test/ChatTextTest.java`), and the phone brand tests (`test/PhoneTest.java`). `test/AppTest.java` uses Robolectric, which has to be set up separately; `test/run.sh` lists what it expects.

## Repository layout

| Path | Contents |
|---|---|
| `app` | App code (Java), resources, and tests |
| `docs` | Design specs and pictures |

## License

[MIT](LICENSE).

## Credits

Font: [Figtree](https://github.com/erikdkennedy/figtree), SIL Open Font License 1.1 ([license text](app/assets/figtree-OFL.txt)).
