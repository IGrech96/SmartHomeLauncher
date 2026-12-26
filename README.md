# Smart Home Launcher — MVP

Android launcher for a Home Assistant wall panel, with a persistent left sidebar.

## Included
- Android HOME launcher intent and Home Assistant WebView.
- Persistent sidebar pinned to the left, with launch shortcuts.
- Home Assistant and Settings content reserve the sidebar width and appear to its right.
- Installed-app picker with app icons, package names, labels and explicit Save/Cancel actions.
- Saved app selection refreshes the running sidebar immediately.
- Light, dark, system and AMOLED Black launcher themes.
- Persistent theme and Home Assistant URL preferences.
- Custom launcher icon.
- VS Code Dev Container and build tasks.

## Build
```bash
./gradlew :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Install on an Android tablet
Enable Developer options and USB debugging on the tablet, connect it to the host, and authorize the computer on the tablet when prompted. Then run these commands in the dev container:

```bash
adb devices -l
adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

Build and install in one step with:

```bash
./gradlew :app:assembleDebug && adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

Repeat the `adb -s ... install` command for each tablet. If only one device is connected, `adb install -r app/build/outputs/apk/debug/app-debug.apk` can be used without `-s`. After installation, select Smart Home Launcher as the Home app if Android prompts you. Grant overlay access in the app; activate **screen lock** in Settings to let the idle timer use Android's standard lock screen. Accessibility access is optional and helps reset the timer while using other apps.

### If a USB-connected tablet is not listed
The dev container is configured to pass `/dev/bus/usb` through, but on Windows/WSL2 the tablet must first be attached to WSL. In Windows PowerShell, use `usbipd list` to find its bus ID, then:

```powershell
usbipd bind --busid YOUR_BUS_ID
usbipd attach --wsl --busid YOUR_BUS_ID
```

Re-run `adb devices -l` inside the container and authorize the debugging prompt on the tablet. Alternatively, on Android 11 or later, use **Developer options → Wireless debugging**: run `adb pair TABLET_IP:PAIRING_PORT`, then `adb connect TABLET_IP:ADB_PORT` using the addresses and ports shown on the tablet, and install with the same `adb -s` command.

## Important limitations
This is still an MVP, not a production kiosk launcher.
- Theme changes affect native launcher screens and sidebar. Home Assistant's WebView theme is configured separately in Home Assistant.
- Android overlays cannot make other apps resize or move their content. This reserved left rail applies to the launcher's Home Assistant and Settings screens; externally launched apps may still extend behind the sidebar.
- Android/OEM versions may restrict overlay and foreground-service behavior.
- `QUERY_ALL_PACKAGES` is restricted by Google Play policy; private/sideloaded deployment is the intended current use.
- Overlay permission does not provide secure kiosk/lock-task behavior or guarantee visibility above protected/system UI.
- Test on the target device; this source archive has not been built on the user's environment.
