# Easy Home

Easy Home is an Android home-screen launcher for older adults. Icons, type, and buttons are large. The colors are high contrast. The home screen keeps the everyday apps in front: Phone, Contacts, WhatsApp, Camera, and Photos.

## Screens

- **Home.** Clock, the five main apps, WhatsApp shortcuts when this phone accepts them, All apps, and Hidden apps. If Easy Home is not the default home app, the screen offers a way to set it.
- **All apps.** Every launchable app that is not hidden, with search. Each row can be opened or changed.
- **Other installed items.** Packages that do not have a home-screen icon. Items you added are listed first. System packages stay behind **Show system items**.
- **App options.** Open, hide, phone settings, and uninstall when Android allows it.
- **Hidden apps.** Apps you hid. They are still installed. **Show again** puts them back. Nothing on this screen was deleted.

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
3. Tap **Set as home screen** and confirm. On Android 10 and later this is the system Home-role dialog. On older versions, or if that dialog is not available, tap **Open home settings** and choose Easy Home.
4. You can also set it under the phone settings: **Apps → Default apps → Home app → Easy Home**. The exact labels vary by phone.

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
- WhatsApp shortcuts (message someone, WhatsApp camera, status) are shown only when `PackageManager` resolves an intent. If this phone's WhatsApp does not export those entry points, the extra buttons are left off. WhatsApp Business (`com.whatsapp.w4b`) is used only when the regular WhatsApp app is not installed.
- On Android 11 and later, packages outside the `<queries>` declaration are hidden from the app unless `QUERY_ALL_PACKAGES` is granted. A Play-distributed build would also need Google's declaration for that permission. Sideloading with the permission in the manifest grants it at install.
