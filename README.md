# Chinese Practice (Native Android App)

A native Android app written in **Kotlin** with **Jetpack Compose** and **Material 3** for memorizing and practicing Simplified Chinese words and sentences.

## Features

- **Words & Sentences Modes**: Switch between practicing imported vocabulary words or sentences from the main screen.
- **File Import in Settings**:
  - Import vocabulary lists from `.words` or `.csv` files.
  - Import sentence lists from `.sentences` or `.csv` files.
  - Supports `Chinese^.English meaning` lines (as well as `^`, `|`, or tab-delimited columns, or plain Chinese lines). Blank lines and `#` comments are ignored.
- **Configurable Practice Order**:
  - **Same order as in file**: Displays items sequentially from top to bottom.
  - **Random order**: Shuffles items into a randomized sequence while preserving **Previous** and **Next** navigation history.
- **Chinese Font Selection in Settings**:
  - Choose between **Default** and 5 popular Simplified Chinese fonts (**Noto Sans SC**, **Noto Serif SC**, **Ma Shan Zheng**, **ZCOOL XiaoWei**, **ZCOOL KuaiLe**), downloaded on demand and cached locally.
- **Mandarin Simplified Pronunciation**:
  - Press the **Pronounce** icon button to stream and cache Mandarin Simplified (`tl=zh-CN`) audio from the Google Translate TTS URL (`https://translate.google.com/translate_tts`).
- **Flashcard Memorization**:
  - **Previous** and **Next** buttons to step through items.
  - Tap **Show PinYin** to show or hide the PinYin under the Chinese word or sentence (using imported PinYin if present, or Android's built-in ICU `Han-Latin` transliterator).
  - Press and hold the **Show Meaning** button to reveal the English meaning below the Chinese word or sentence.

## Project Structure

- `app/src/main/java/com/example/chinesepractice/MainActivity.kt` — App entry point and Compose navigation.
- `app/src/main/java/com/example/chinesepractice/model/PracticeModels.kt` — Core models (`PracticeType`, `OrderMode`, `StudyItem`, `ImportedDeck`) and sequence builder.
- `app/src/main/java/com/example/chinesepractice/data/StudyFileParser.kt` — `.words`, `.sentences`, and `.csv` extension validation and parser.
- `app/src/main/java/com/example/chinesepractice/data/PinyinResolver.kt` — Resolves PinYin from imported files or Android ICU `Han-Latin` transliteration.
- `app/src/main/java/com/example/chinesepractice/data/PracticeRepository.kt` — SAF file import and local persistence.
- `app/src/main/java/com/example/chinesepractice/audio/GoogleTranslateTtsPlayer.kt` — Google Translate TTS (`zh-CN`) URL builder, MP3 cache, and `MediaPlayer` playback.
- `app/src/main/java/com/example/chinesepractice/ui/ChineseFontManager.kt` — Downloads, caches, and loads the selectable Simplified Chinese `.ttf` fonts.
- `app/src/main/java/com/example/chinesepractice/ui/PracticeViewModel.kt` — Practice and Settings state management.
- `app/src/main/java/com/example/chinesepractice/ui/PracticeScreen.kt` — Main practice flashcard UI.
- `app/src/main/java/com/example/chinesepractice/ui/SettingsScreen.kt` — File import and order configuration UI.
- `samples/example_words.csv` & `samples/example_sentences.csv` — Example `.csv` files using the `Chinese^.English` format.
- `samples/sample_hsk1.words` & `samples/sample_daily.sentences` — Sample `.words` / `.sentences` files.

## Building & Running

1. Open the project folder in **Android Studio** (Ladybug / 2024.2+ recommended).
2. Let Android Studio sync Gradle (it will download the Gradle wrapper/dependencies and configure the Android SDK).
3. Run the `app` configuration on an Android emulator or physical device (API 24+, with internet access for Google Translate pronunciation).
4. Run unit tests via Android Studio or `./gradlew testDebugUnitTest`.
