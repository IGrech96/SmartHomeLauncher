# Smart Home Launcher — MVP

Android launcher for a Home Assistant wall panel, with a persistent floating sidebar.

## Included
- Android HOME launcher intent and full-screen Home Assistant WebView.
- Floating sidebar overlay with launch shortcuts.
- Installed-app picker with app icons, package names, labels and explicit Save/Cancel actions.
- Saved app selection refreshes the running sidebar immediately.
- Light, dark, system and AMOLED Black launcher themes.
- Persistent theme and Home Assistant URL preferences.
- Custom launcher icon.
- VS Code Dev Container and build tasks.

## Build
```bash
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Important limitations
This is still an MVP, not a production kiosk launcher.
- Theme changes affect native launcher screens and sidebar. Home Assistant's WebView theme is configured separately in Home Assistant.
- The sidebar position selector is still a UI placeholder; left/right persistence is not implemented in this update.
- Android/OEM versions may restrict overlay and foreground-service behavior.
- `QUERY_ALL_PACKAGES` is restricted by Google Play policy; private/sideloaded deployment is the intended current use.
- Overlay permission does not provide secure kiosk/lock-task behavior or guarantee visibility above protected/system UI.
- Test on the target device; this source archive has not been built on the user's environment.
