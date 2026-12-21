# Rahgeer Keyboard — Release QA checklist

Use this checklist for every release. A successful GitHub Actions build confirms compilation and APK packaging; it does not prove input-method behavior on a physical device.

## Automated checks currently available
- GitHub Actions runs the Gradle assembleDebug task.
- The workflow uploads the generated APK as the rahgir-keyboard-apk artifact.
- The workflow publishes a release after a successful build.
- There is currently no Android instrumentation/UI test suite in the repository.

## Manual device checks required
- [ ] Install the APK over the previous version and confirm existing preferences remain.
- [ ] Enable Rahgeer Keyboard in Android input-method settings and select it in a text field.
- [ ] Type and delete text in Urdu, Saraiki, English, and Sindhi.
- [ ] Confirm word suggestions and language switching.
- [ ] Open every phrase category; verify each phrase appears in a two-column grid with alternating distinct tile colors and compact readable text.
- [ ] Tap a phrase and confirm it is inserted once, correctly, into the active text field.
- [ ] Long-press a phrase and test copy, favorite/unfavorite, share; test edit/delete/reorder in My Phrases.
- [ ] Search phrases and verify results insert correctly.
- [ ] Test clipboard, emoji, symbols, calculator, voice input, and AI helper where available.
- [ ] Check keyboard layout in portrait and landscape, and on a narrow screen.
- [ ] Check light/dark appearance, Nastaliq setting, sound, and vibration settings.
- [ ] Reopen the app and confirm settings, favorites, and custom phrases persist.

## Release rule
Do not mark device QA complete until the checks above have been performed on a real Android device and the device/Android version and any failures are recorded.
