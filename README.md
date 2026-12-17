# ALTRON 0.2: implementation report

## Status
| Feature | State |
|---|---|
| Backend auth, validation, reply handling | Tested with a fake Gemini (`node backend/test.js`) |
| Real Gemini answers in Uzbek | Written, untested; needs API key |
| Android app (all modules) | Written, **never compiled or run** |
| Uzbek speech input | Untested; depends on the phone's Google speech service; typing is the fallback |
| Speech output | Untested; uz-UZ, else Turkish voice with respelling, else text only |
| App launch ("Telegramni och") | Untested; launcher apps only; short commands work offline |
| History (Room) | Untested; kept on the phone, last 10 turns sent to the server |
| Wake word | **Not working.** Interface and abstract service only |
| Calls, SMS, alarms, reminders, web search | Not implemented |

## Gradle wrapper
`gradle-wrapper.jar` and `gradlew` are **not included**: no internet here to fetch the official files. Get them by running `gradle wrapper --gradle-version 8.10.2` (installed Gradle), or push the project to GitHub: `.github/workflows/build.yml` generates them, builds the APK and uploads both. Android Studio can also sync from `gradle-wrapper.properties`.

## Backend
Get a key in Google AI Studio. In `backend/`:

    GEMINI_API_KEY=your-key APP_TOKEN=long-random-string node server.js

Windows PowerShell: set `$env:GEMINI_API_KEY` and `$env:APP_TOKEN` first, then `node server.js`.

- Optional: `GEMINI_MODEL` (default gemini-3.8-flash), `PORT` (8080).
- Debug APK allows `http://PC-IP:8080` on the same trusted Wi-Fi (the token is sent unencrypted). Elsewhere use HTTPS hosting.
- The Gemini key stays on the server. Enter URL and token in the app (SERVER button); they are not built into the APK.

## Build and install
1. Open the folder in Android Studio (JDK 17), let it sync, then Build APK.
2. APK: `app/build/outputs/apk/debug/app-debug.apk`.
3. Redmi 10A: tap "MIUI version" 7 times, enable USB debugging and "Install via USB", press Run. If v0.1 was signed on another computer, uninstall it first.

## Permissions
- RECORD_AUDIO: speech input, asked when you tap GAPIRISH.
- INTERNET: calls to your server.
- Package visibility query (not a prompt): find launchable apps.
- Later, for the wake word: FOREGROUND_SERVICE (plus FOREGROUND_SERVICE_MICROPHONE with target 34).

## Test checklist
1. `node backend/test.js` prints PASS.
2. Deny the microphone, then allow it.
3. Type "Salom" and check for an Uzbek reply.
4. Say "Kamerani och".
5. Restart: history remains. Delete it and restart.
6. Turn the server off: an error appears, no crash.
