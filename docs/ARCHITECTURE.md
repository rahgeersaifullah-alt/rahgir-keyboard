# Rahgeer Keyboard — Modular Architecture & Change Rules

## Purpose
Rahgeer Keyboard remains one app and one installable APK. Internally, each feature is kept in its own Kotlin source file so a change request can target one feature without rewriting unrelated features.

## Current module map

| Module / file | Responsibility | Change boundary |
|---|---|---|
| `RahgirIME.kt` | Keyboard service, key layout, language selection, input connection, keyboard interactions | Only keyboard screen/service behavior |
| `Words.kt` | Word suggestions and language word data | Only dictionary/suggestion data and logic |
| `Phrases.kt` | Phrase categories, phrase content, favorites/custom phrase integration | Only phrase library behavior/content |
| `MainActivity.kt` | App home, settings and setup screens | Only app settings/home UI |
| `VoiceActivity.kt` | Voice input flow | Only speech recognition UI/flow |
| `AiHelper.kt` | Optional AI text helper and network request | Only AI helper behavior |
| `Calc.kt` | Calculator parser and calculations | Only calculator logic |
| `Haptics.kt` | Key vibration feedback | Only haptic feedback |

## Shared contracts
- Package and app identity remain `com.rahgir.keyboard`.
- Keep existing language IDs and saved preference keys backward-compatible.
- Do not rename public functions, preference keys, intent extras, or resource IDs unless a migration is added.
- Feature modules may use Android platform APIs and shared app preferences, but must not duplicate another module's data.
- Shared UI helpers or constants must be placed in a clearly named shared file; do not copy/paste competing implementations into feature files.
- The phrase library stays additive: Urdu, Saraiki and English data must not be overwritten when adding another language.

## Rules for every future change request
1. Identify the exact target module from the map above.
2. Edit only that module and the minimum required integration point.
3. Do not replace the whole keyboard service, settings screen, or phrase library for a small feature request.
4. If a shared contract must change, document why and update only its direct callers.
5. Keep unrelated modules byte-for-byte unchanged where practical.
6. Run the full Android build after each change. A green build proves compilation/package creation, not real-device behavior.
7. For behavior changes, provide a focused manual test checklist and do not claim device testing unless it was actually performed.

## Change request format
Use a narrow instruction such as:
- `Only change Phrases.kt: add 20 Sindhi condolence phrases. Keep all other categories, languages, favorites and settings unchanged.`
- `Only change Haptics.kt: add a vibration strength option. Do not alter key layout or phrase behavior.`
- `Only change Words.kt: improve Saraiki suggestions. Do not change language selection or keyboard layout.`

## Current build pipeline note
The Android project is currently assembled by `.github/workflows/build.yml`. The generated Android project already contains separate Kotlin files listed above, but their source text is currently embedded in the workflow script. Moving those source files into normal tracked project paths is a separate build-pipeline migration and should be done as a dedicated, verified task rather than mixed into a feature edit.
