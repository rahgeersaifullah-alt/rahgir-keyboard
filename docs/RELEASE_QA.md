# Rahgeer Keyboard — Release QA checklist

Use this checklist for every release. A successful GitHub Actions build confirms compilation and APK packaging; it does not prove input-method behavior on a physical device.

## Automated checks currently available
- GitHub Actions runs the Gradle assembleDebug task.
- The workflow uploads the generated APK as the rahgir-keyboard-apk artifact.
- The workflow publishes a release after a successful build.
- There is currently no Android instrumentation/UI test suite in the repository.

## New interface checks
- [ ] On the setup screen, verify the two-step progress bar changes from 0% to 50% to 100% as the keyboard is enabled and selected.
- [ ] Verify the update download bar and percentage track the actual APK download; Android's system installer handles the final installation confirmation.
- [ ] Confirm Urdu onboarding text uses the bundled Nastaliq font when the asset is available and falls back cleanly when it is not.
- [ ] Confirm only Urdu, English, and Saraiki remain pinned above the keyboard.
- [ ] Open the plus-language picker, select Sindhi/Pashto/Balochi/Persian/Arabic/Hindi, and verify it closes and activates the selected layout.
- [ ] Confirm the location label is a compact chip beside date/weather rather than a full-width row.

## Global country/language picker checks
- [ ] Search for Pakistan and verify its regional language list includes Urdu, Saraiki, Punjabi, Sindhi, Pashto, Balochi, Brahui, Kashmiri, Hindko, Khowar, Shina, Balti, Wakhi and Burushaski.
- [ ] Search for India and verify its scheduled languages are available in the country-filtered catalog.
- [ ] Search countries by localized name and ISO country code.
- [ ] Search all languages by English name, native name, or language code.
- [ ] Verify a supported layout (Urdu, English, Saraiki, Sindhi, Pashto, Balochi, Persian, Arabic, Hindi) activates and remains selected after reopening the keyboard.
- [ ] Verify catalog-only entries are clearly marked as awaiting a dedicated layout and cannot silently switch to an unrelated keyboard.
- [ ] Confirm country/language picker does not change the three pinned language shortcuts or existing keyboard preferences.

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
