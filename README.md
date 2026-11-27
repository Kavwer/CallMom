# Call Mom – a simple calling app for the Doro Aurora A10

**What it does:**
- One big green "Call Mom" button. One tap and it calls with the speaker on.
- When Mom calls, it answers automatically after 8 seconds and turns on the speaker.
- Extra numbers can also be answered automatically (one per line in settings, e.g. `John 12345678`).
- Two ways to call straight from the home screen (no screen in between):
  - **"Call Mom now" icon** – an extra app icon that calls immediately. Works on Doro's home screen.
  - **Widget** – a big green button. Only works if the home screen supports widgets.
- Other callers: a big green "Answer" button (the green hardware button works too).
- "Hang up" must be held for 0.8 seconds so a tremor doesn't hang up by accident.
- Extra taps on "Call Mom" within 3 seconds are ignored.

## 1. Build the APK
In Android Studio: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**
(newer versions: **Build → Generate App Bundles or APKs → Generate APKs**).
The file ends up in `app/build/outputs/apk/debug/CallMom-debug.apk`.

## 2. Install on the phone
- **Via Google Drive:** upload `CallMom-debug.apk`, open it on the phone, tap **Install**, and allow installing unknown apps when asked. If Play Protect warns about it: **More details → Install anyway**.
- **Via USB:** turn on USB debugging (Settings → About phone → tap **Build number** 7 times, then Settings → System → Developer options → **USB debugging**), plug in, and press ▶ Run in Android Studio.

## 3. Set up the app on the phone
1. Open the app. Tap the green button → settings.
2. Enter Mom's name and number, plus any extra numbers to answer automatically → **Save** → allow calls.
3. Tap **Make default phone app** → choose "Call Mom".
   *This is required for automatic answering.*
4. Add the icon to the home screen: **Organise home screen pages → Add an app to the home screen → Call Mom now** (calls directly) or **Call Mom** (opens the big button first).

Open settings later by **pressing and holding** the small grey text at the bottom.

## Good to know
- Once the app is the default phone app, **all** calls go through it (also from contacts and the SOS button) and use the speaker. To undo: Settings → Apps → Default apps → Phone app → choose Doro's again.
- The hold time on "Hang up" is set in `CallActivity.kt` (`HANG_UP_HOLD_MS`). 0 = normal tap.
- Number matching compares the last 8 digits (Danish numbers are 8 digits), so `+45 12 34 56 78` and `12345678` are the same number.
