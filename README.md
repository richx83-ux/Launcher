# Easy Home

Easy Home is an Android home-screen launcher for older adults. Icons and type are large. The colors are high contrast.

The everyday home screen is a large clock (the time, then one line such as Tuesday 15th December) and large icons. There are no Open or Options buttons on that screen. Tapping an icon opens the app. A **Switch launcher** button appears only after admin turns on **Show switch launcher button**. It opens the system Home app list (`Settings.ACTION_HOME_SETTINGS`) so another launcher can be chosen. The home page shows up to 12 icons: Phone, Contacts, WhatsApp, Camera, Photos, and a few more such as Messages, Calendar, and Clock when they are installed and not hidden. Camera and status shortcuts appear only when this phone's WhatsApp accepts them. A specific person is added from WhatsApp’s Add to home screen, not as a built-in chat icon. Admin can set **Icon size** to **Small**. That keeps Phone, WhatsApp, and the other main icons large, and shows contact shortcuts two on a row, each as wide as a main icon, with a round photo and the name. **Normal** leaves every icon large. The choice is saved on the phone.

## End user and admin

**End user.** The home screen only. Pressing Back stays there. Icons cannot be dragged.

**Admin.** Press and hold the large time for 5 seconds, then enter **1234**. The home screen then shows an **Admin** bar. Hold an icon and drag it, including a contact shortcut. That order is saved. **Leave admin** hides the bar and turns dragging off. Until you leave (or the app process ends), **Admin settings** or a tap on the time opens the rest of admin. Admin can set Easy Home as the home app, pin or remove home icons (12 at most), hide apps, open uninstall or the system App info screen, and turn on **Show switch launcher button**. Hiding does not delete an app. The switch-launcher button stays off until that setting is on.

## Screens

- **Home.** Centered time, then one line with the weekday, the date, and the month, then large icons. Hold the time for 5 seconds, then enter the admin number. The Admin bar and icon dragging appear only after that. **Switch launcher** is hidden unless admin has turned it on.
- **Admin.** Set as home, **Show switch launcher button**, **Icon size** (Normal or Small), the current home icons with **Remove from home**, saved chat shortcuts that did not fit, All apps, Hidden apps, and Other installed items.
- **All apps.** Every launchable app that is not hidden, with search. Each row can be opened or changed. Admin only.
- **Other installed items.** Packages that do not have a home-screen icon. Items you added are listed first. System packages stay behind **Show system items**. Admin only.
- **App options.** Open, pin or remove from home, hide, phone settings, and uninstall when Android allows it. Admin only.
- **Hidden apps.** Apps you hid. They are still installed. **Show again** puts them back. Nothing on this screen was deleted. Admin only.

## Build

You need JDK 17 or newer and Android SDK 35 (platform and build-tools 35).

```bash
export ANDROID_HOME="$HOME/android-sdk"   # or your SDK path
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

## Install and set it as the home app

1. Install the APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
2. Open **Easy Home** from the current launcher, or press Home if Android asks which home app to use.
3. Set the default home app under phone settings: **Apps → Default apps → Home app → Easy Home**. The exact labels vary by phone.
4. Or hold the large time on the Easy Home screen for 5 seconds, enter **1234**, then tap **Set as home screen**. On Android 10 and later that is the system Home-role dialog. If it is missing, tap **Open home settings**.

Pressing Home should then open Easy Home. Pressing Back on the home screen does nothing, so it does not drop you into another launcher.

## Permissions

Easy Home asks for one install-time permission:

- `QUERY_ALL_PACKAGES`, so **Other installed items** can list packages that have no icon. There is no runtime permission dialog. Launchable apps are also declared with a `<queries>` intent for `MAIN` / `LAUNCHER`, which is the supported way for a launcher to see the app list.

It does not request contacts, phone, camera, or storage access. Phone, Contacts, Camera, and Photos are opened with the normal system intents, so those apps ask for their own permissions.

Uninstall uses `Intent.ACTION_DELETE`, which always shows the Android confirmation screen. Easy Home does not request `DELETE_PACKAGES` or `REQUEST_DELETE_PACKAGES`, and it cannot remove an app on its own.

## Android limits

A third-party launcher cannot silently uninstall or disable packages.

- **Uninstall** always hands off to the system UI. Nothing is removed until the person confirms there.
- **System apps** (`FLAG_SYSTEM` without an update) do not get an Uninstall button. Easy Home cannot delete them.
- **Updated system apps** can offer **Uninstall update**. That restores the version that came with the phone. It does not remove the system app.
- **Disable** is not something this app can do. `PackageManager.setApplicationEnabledSetting` requires a privileged or device-owner app. **Open phone settings for this app** opens the system App info screen, where Disable appears only if Android allows it for that package. Some protected packages do not offer Disable at all.
- **Hide** only removes an app from Easy Home. The package stays installed and keeps running. Hidden apps can be shown again from **Hidden apps**. The screen says they were not deleted.
- **A specific WhatsApp chat** is added from WhatsApp’s own Add to home screen action while Easy Home is the home app. That sends `ShortcutManager.requestPinShortcut`, which opens Easy Home’s confirm screen (`CONFIRM_PIN_SHORTCUT`). Older apps can send `com.android.launcher.action.INSTALL_SHORTCUT`; that also opens the confirm screen, and nothing is pinned until Add is tapped. The contact name and icon are saved and shown as a large home icon that opens that chat. The page still holds at most 12 icons. If it is full, the shortcut is kept under Admin → Saved shortcuts until another icon is removed and it is pinned. There is no built-in “WhatsApp chat” tile. A saved layout that still has the old `whatsapp_chat` key drops that key the next time the home screen opens. Contact shortcuts (`sc:`) stay. Camera and status icons are shown only when an intent resolves. WhatsApp Business (`com.whatsapp.w4b`) is used only when the regular WhatsApp app is not installed.
- On Android 11 and later, packages outside the `<queries>` declaration are hidden from the app unless `QUERY_ALL_PACKAGES` is granted. A Play-distributed build would also need Google's declaration for that permission. Sideloading with the permission in the manifest grants it at install.
