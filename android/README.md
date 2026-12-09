# BelanjaWise Android app

One app does everything: it shows the BelanjaWise website (same pages, same login) and, in the
background, records every payment notification from your e-wallets and banks automatically.

```
Touch 'n Go: "You have paid RM12.50 to Restoran Ali Maju"
        |  the app reads it (only payment apps, only notifications with an RM amount)
        v
POST https://belanjawise-6t77.onrender.com/api/notifications   (with your login)
        |  the server reads the payment, picks the category, saves it
        v
Phone notification: "Saved: -RM12.50 Food"  (+ a budget warning at 80% / 100%)
```

iPhone does not let any app read other apps' notifications. iPhone users use the website (Add to
Home Screen) and paste or share notifications.

## Install on a phone

1. Copy `BelanjaWise.apk` to the phone and open it. Allow "Install unknown apps" for the app you
   opened it with (Files, Chrome, Telegram...).
2. Open BelanjaWise and log in (or create an account), like on the website.
3. The app asks **Save payments automatically?** Tap **Allow** and turn BelanjaWise on.
4. **Android 13 and newer:** if the switch is grey ("restricted setting"), open
   *Settings > Apps > BelanjaWise*, tap the **⋮** menu, choose **Allow restricted settings**, then turn
   it on again. Android does this for every app that was not installed from a store.
5. Some phones (Xiaomi, Oppo, Vivo, Huawei, Samsung) stop background apps to save battery. If
   payments stop arriving, set BelanjaWise's battery use to *Unrestricted* / *No restrictions*.

Settings in the app shows whether automatic import is on.

## Which notifications are read

Automatic import accepts notifications from known Android package names. Supported apps include
Touch 'n Go eWallet, ShopeePay / Shopee, Grab, Boost, MAE, CIMB Clicks / OCTO, RHB, Hong Leong
Connect, Public Bank MyPB / PB engage, AmOnline, iRakyat Mobile Banking, BIMB Mobile, UOB TMRW Malaysia,
myBSN, allianceonline,
GXBank, AEON Bank, Ryt Bank, Boost Bank, and BigPay.

Bank alerts with an RM or MYR amount must describe a completed transaction. The phone filters out
recognized pending, failed, approval, verification, and promotional notices before upload. Successful
incoming and outgoing payments are recorded under the originating app. Notification wording can
vary by bank and app version.

A notification that can't be sent (no internet, the free server is waking up) waits on the phone and
is sent with the next one or when the app is opened. The same notification is never sent twice.
If the login has expired, the app shows "Log in to BelanjaWise again".

## Build

**On GitHub (no setup needed):** every push to `main` that changes the app builds `BelanjaWise.apk` and
publishes it on the repository's Releases page as `app-v<versionName>` (workflow
`.github/workflows/android.yml`). You can also run it by hand from the Actions tab. For a new
version, raise `versionCode` and `versionName` in `app/build.gradle`.

The app's screens are the website, so a change to the web pages reaches every installed app as soon
as the server is deployed. A new APK is only needed for changes to the Android code itself.

**On your computer:** needs the Android SDK (Android Studio installs it) and JDK 17.

- Android Studio: *Open* the `android/` folder, then *Build > Build APK(s)*.
- Command line, with Gradle 8.14 installed: `gradle assembleRelease` in `android/`. The APK is
  `app/build/outputs/apk/release/app-release.apk`; rename it to `BelanjaWise.apk`.

The release APK is signed with Android's debug key so it installs for demos. For a store release, make
your own keystore (never commit it, `*.jks` and `*.keystore` are git-ignored) and sign with it.

### Test it on the emulator against the local server

```
./web/run.sh 8083
gradle assembleDebug -PserverUrl=http://10.0.2.2:8083
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd notification allow_listener my.belanjawise.app/my.belanjawise.app.PaymentListener
adb shell "cmd notification post -S bigtext -t 'Touch n Go eWallet' t1 'You have paid RM12.50 to Restoran Ali Maju'"
```

`10.0.2.2` is this computer as seen from the emulator. Debug builds also accept notifications posted
by `adb shell cmd notification post`, so you can test without the real payment apps.

## Files

| File | Role |
|---|---|
| `MainActivity.java` | The website in a WebView; asks for notification access; opens shared text in the import form; gives the page `window.BelanjaWise` (is access on, open the setting) |
| `PaymentListener.java` | The notification listener: filters payment apps and amounts, queues, sends |
| `PaymentApps.java` | Package names of the payment apps and the server's app codes |
| `Outbox.java` | The waiting notifications and the ones already seen, in the app's private storage |
| `Uploader.java` | Sends them to `/api/notifications` with the WebView's login cookie, on a background thread |
| `Notifier.java` | "Saved: -RM12.50 Food" and "Log in again" notifications |

No libraries: plain Android SDK. The server side is `WebServer.apiNotifications` in `web/`.
