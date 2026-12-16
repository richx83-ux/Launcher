# Easy Home

Easy Home is an Android home-screen launcher for older adults. Icons and type are large. The colors are high contrast.

The everyday home screen is a large clock (the time, then one line such as Tuesday 15th December) and icons. There are no Open or Options buttons on that screen. Tapping an icon opens the app. **Switch launcher** is an icon on the home screen only while admin is unlocked, and only after **Show switch launcher button** is on. It opens the system Home app list (`Settings.ACTION_HOME_SETTINGS`) so another launcher can be chosen. The home page shows up to 12 icons, two on a row: Phone, Contacts, WhatsApp, Camera, Photos, and a few more such as Calendar and Clock when they are installed and not hidden. Those are full height. Google Messages and a contact added from WhatsApp are half that height, with the picture and the name on one row. Two half-height tiles stack in one column, filling the space of one full icon. Other icons stay full height and each take a whole cell until admin sets them to half. Camera and status shortcuts appear only when this phone's WhatsApp accepts them. A specific person is added from WhatsApp’s Add to home screen, not as a built-in chat icon.

## End user and admin

**End user.** The home screen only. Pressing Back stays there. Icons cannot be dragged. The status bar is hidden. A small green Wi-Fi mark sits to the left of the clock when Wi-Fi is on and connected. Tapping that mark does nothing. Battery level sits to the right of the clock. If the battery is under 40% and the phone is not plugged in, the screen says **Plug in to charge**. If Wi-Fi is off, a yellow control under the date turns it on. If the radio is on but not joined, the screen says it is not connected and a tap does nothing. That press does not open a settings screen. **Sound off** is in the icon grid, as wide as one icon and half as tall. It is on the everyday home screen. A tap while sound is on asks 1 hour, 3 hours, 8 hours, or until it is turned off, then sets the ringer to silent. While a timer is running, the button shows the time left and updates it while the home screen is open. Until it is turned off has no countdown. When a timed choice ends, the ringer returns to normal and the button leaves red, including while Easy Home is in the background. A tap while it is red turns sound on and cancels the timer. It does not open the volume panel and does not change media volume. The button is red while the phone is silent. In admin, hold it and drop it on another home icon to move it. That order is saved. It does not use one of the 12 app slots. Google Messages and each WhatsApp chat shortcut are the same half height, with the icon and the name on one row. Two of those tiles stack in one cell. A full icon still takes the whole cell. The saved order is what puts them back that way after a drag. A ringing call or a new WhatsApp is a large icon in the middle of the screen, two home icons wide and two tall. A tap opens that call or that chat. The icon is gone when nothing is waiting.

**Admin.** Tap the large time five times, or press and hold it for 5 seconds, then enter **1234**. The status bar is shown again. Icons are added at the end of the grid: **Settings** (the phone’s Settings app), **All apps** (tap **Open** to start one), **Admin settings**, and **Exit admin**. Tap **Exit admin** to leave. Those icons are not on the everyday home screen. Hold any home icon, including a contact shortcut or **Sound off**, and drop it on another one. Apps, contacts, and **Sound off** are one list, and that order is saved. **Sound off** does not count toward the 12 apps. A tap on the time also opens admin until you exit (or the app process ends). To put an installed app on the home screen: **Admin settings**, **Add an app**, then **Add to home screen** on that app. The home screen holds 12 icons. On each home icon, **Use half height** or **Use full height** saves that size. **Sound off** is not in that list. **Options** on the same row opens hide, uninstall, and the other controls. Hiding does not delete an app. The switch-launcher icon stays off until **Show switch launcher button** is on, and it only appears while admin is unlocked. **Allow call and WhatsApp alerts** opens Android’s notification access screen. Turn Easy Home on there once. After that, a large icon in the middle of the home screen shows a ringing call or a new WhatsApp. A tap opens it. The icon is hidden when nothing is waiting.

## Screens

- **Home.** Centered time, with a small green Wi-Fi symbol on the left of that row when Wi-Fi is connected. That symbol is status only. The battery icon and percentage sit on the right. Under the time, **Plug in to charge** when the battery is under 40% and unplugged, then one line with the weekday, the date, and the month. A ringing call or an unread WhatsApp is a large icon in the middle, two icons wide and two tall, separate from the date. A tap opens the call or the chat. That icon is hidden when there is nothing to show. Home icons stay two on a row underneath and are not covered. **Sound off**, Google Messages, and WhatsApp chat shortcuts are half a tile tall and stack two to a cell. A half-height icon shows its picture and name side by side. A full icon takes the whole cell. The status bar is hidden until admin is unlocked. Tap the time five times, or hold it for 5 seconds, then enter the code. After that, **Settings**, **All apps**, **Admin settings**, and **Exit admin** are added in the grid, and every home icon, including a contact shortcut and **Sound off**, can be dragged. **Switch launcher** is an icon in that grid only while admin is unlocked and the setting is on.
- **All apps.** The list opened from the home **All apps** icon. Tap **Open** to start an app. Admin only.
- **Admin.** Set as home, **Allow call and WhatsApp alerts**, **Reset volume to maximum**, **Show switch launcher button**, the current home icons with **Remove from home** and **Use half height** or **Use full height**, saved chat shortcuts that did not fit, **Add an app**, Hidden apps, and Other installed items. **Exit admin** is at the bottom. Half height is saved with the icon and does not change **Sound off**. **Reset volume to maximum** starts on.
- **Add an app.** Every launchable app that is not hidden, with search. **Add to home screen** puts it with the clock. **Remove from home** takes it off. **Options** opens the other controls. Admin only.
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
- **A specific WhatsApp chat** is added from WhatsApp’s own Add to home screen action while Easy Home is the home app. That sends `ShortcutManager.requestPinShortcut`, which opens Easy Home’s confirm screen (`CONFIRM_PIN_SHORTCUT`). Older apps can send `com.android.launcher.action.INSTALL_SHORTCUT`; that also opens the confirm screen, and nothing is pinned until Add is tapped. The contact name and icon are saved and shown as a home icon at half the height of a normal tile, with the photo and name on one row, that opens that chat. The page still holds at most 12 icons. If it is full, the shortcut is kept under Admin → Saved shortcuts until another icon is removed and it is pinned. There is no built-in “WhatsApp chat” tile. A saved layout that still has the old `whatsapp_chat` key drops that key the next time the home screen opens. Contact shortcuts (`sc:`) stay. Camera and status icons are shown only when an intent resolves. WhatsApp Business (`com.whatsapp.w4b`) is used only when the regular WhatsApp app is not installed.
- On Android 11 and later, packages outside the `<queries>` declaration are hidden from the app unless `QUERY_ALL_PACKAGES` is granted. A Play-distributed build would also need Google's declaration for that permission. Sideloading with the permission in the manifest grants it at install.
- **Wi-Fi on a senior phone.** When Wi-Fi is on and the phone has joined a network, a small green Wi-Fi symbol sits to the left of the clock. That symbol is status only. If the radio is on but not joined, a line says **Wi-Fi is not connected** and a tap does nothing. While Wi-Fi is on, no home control calls `setWifiEnabled(false)`, cycles the radio, opens a Wi-Fi panel or network picker, or shows a toast about turning it off. When it is off, a yellow **Wi-Fi off. Tap to turn on** control under the date turns it on with `WifiManager.setWifiEnabled(true)`. That press never opens `Settings.Panel.ACTION_WIFI` or Wi-Fi settings. The symbol follows the radio plus a joined Wi-Fi network. It does not read `Settings.Global.WIFI_ON`, which can be 0 while the phone is already connected. Android only allows `setWifiEnabled` from an app process when the app targets API 28 or lower, so this project stays on targetSdk 28. `cmd wifi set-wifi-enabled` turns the radio for the shell user and fails from the app, so the app does not run it. A toast after the turn-on control says **Wi-Fi is on** or **Wi-Fi did not change**.
- **Calls and WhatsApp in the middle of the home screen.** Easy Home uses a notification listener. It does not ask for phone-call or contacts permissions. In **Admin settings**, tap **Allow call and WhatsApp alerts** once. Android opens notification access. Turn Easy Home on. Easy Home then reads notifications already in the shade, including a WhatsApp that is already there, and also reads new ones. A WhatsApp chat still counts if its title is only WhatsApp, it is not marked as a group summary, or it is on an individual-chat channel. The home screen shows one large icon, two home icons wide and two tall, under the date and above the icon grid. The words on it match the notice: **Name is ringing**, **Someone is ringing**, **Missed call**, or **New messages**. A ringing call uses that spot (a tap opens the incoming call). A missed call uses it when nobody is ringing. Otherwise an unread WhatsApp uses it (a tap opens that chat). The icon is gone when there is nothing to show. The clock, the date, and the home icons stay.
- **Battery.** The clock row shows a battery icon and the percentage. Under 40%, and only when the phone is not plugged in, a large line says **Plug in to charge**.
- **Status bar.** Everyday home hides the status bar (`SYSTEM_UI_FLAG_FULLSCREEN`, `SYSTEM_UI_FLAG_IMMERSIVE_STICKY`, and `WindowInsetsController`). Admin mode shows it again. A swipe can still open the notification shade.
- **Volume.** **Reset volume to maximum** is on in Admin settings until someone turns it off. While it is on, media, ring, alarm, and phone-call volume are kept at maximum. If any of them is lowered, Easy Home puts it back to 100%. It checks when the home screen opens and whenever the phone reports a volume change. It does not open the volume panel. While the switch is off, no stream is raised. **Sound off** asks 1 hour, 3 hours, 8 hours, or until it is turned off, then sets `AudioManager` to `RINGER_MODE_SILENT`. While that timer is running, the button shows the time left. An `AlarmManager` exact alarm sets `RINGER_MODE_NORMAL` when a timed choice ends, even if Easy Home is in the background. Tapping the red button turns sound on immediately and cancels that alarm. That tap does not change media volume. While the ringer is silent, ring volume is left alone so raising it does not turn sound back on. Its place in the grid is saved with the other icons. It is not one of the 12 apps.
- **Swipe lock.** When the lock screen is only a swipe, Easy Home asks Android to dismiss it as the screen turns on (`Activity.setShowWhenLocked` and `KeyguardManager.requestDismissKeyguard`). A PIN, pattern, or password is not changed and is not covered. On a Samsung Galaxy A23 the system swipe screen can still appear. Run this once from a computer, and do not run `locksettings clear`:

```bash
adb shell locksettings set-disabled true
```

That switches Swipe to None. If a secure lock is already set, Android leaves it in place.
