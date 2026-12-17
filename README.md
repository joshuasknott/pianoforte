# ![Pianoforte — Android · Piano practice](.github/readme-cover.svg)

Pick a piece, follow the highlighted keys or listen to the arrangement play itself. Pianoforte is an Android app built with Jetpack Compose. Its on-device synthesizer plays several notes at once, and its tutor responds to the notes you play.

[Features](#features) · [Building](#building) · [Testing](#testing) · [Architecture](#architecture)

## Features

- **Interactive AI Piano Tutor** — a chat-style tutor that explains chords, keys, and tempo, and
  reacts to the notes you play on the on-screen keyboard.
- **Polyphonic software synthesizer** — a real-time additive synth (`AudioSynth`) renders a
  piano-like tone with a percussive envelope and click-free attack/release directly to an
  `AudioTrack`. No audio assets required.
- **Music theory engine** — `MusicEngine` ships hand-arranged classics (Für Elise, Moonlight
  Sonata, Canon in D, …) and generates deterministic, seed-based arrangements for any other title.
- **Three practice modes**
  - **Guide** — highlights the next note to play and advances when you hit it correctly.
  - **Play** — performs the piece automatically with animated falling-tile visualization.
  - **Free Play** — open keyboard for improvisation.
- **Hand isolation** — practice right hand, left hand, or both together.
- **Adjustable tempo** — 0.5× to 1.5× playback speed.
- **Animated sheet music** — a rendered grand staff (treble + bass clef) with scrolling notes,
  ledger lines, and accidentals.
- **Falling-tiles view** — a Guitar-Hero-style visualization synchronized with playback.
- **Light & dark themes** — respects the system theme; all surfaces, keys, and tiles use Material 3
  color tokens.

## Architecture

```
app/src/main/java/com/example/pianoforte/
├── MainActivity.kt            # Entry point + splash screen
├── Navigation.kt / Keys.kt    # Navigation3 back stack (Main → Lesson)
├── audio/AudioSynth.kt        # Real-time additive synth on a dedicated thread
├── music/MusicEngine.kt       # Note data, arrangements, procedural generator
├── tutor/AIPianoTutor.kt      # Conversational tutor state machine
├── theme/                     # Material 3 color schemes & typography
└── ui/
    ├── main/MainScreen.kt     # Home: search + recommended lessons
    ├── main/LessonScreen.kt   # Lesson: chat, controls, keyboard, playback
    └── components/            # PianoKeyboard, SheetMusicView, PianoTilesView
```

The app follows a unidirectional flow: `AIPianoTutor` is a pure state machine that produces an
immutable `TutorState`; the Compose UI renders that state and feeds user actions back in. This
keeps the audio engine, music data, and UI cleanly separated and makes the tutor logic fully
unit-testable without a device.

## Building

Pianoforte targets the latest Android SDK and requires **JDK 17+** to build (AGP 9.x requirement).

```bash
# Point Gradle at JDK 17+ (Temurin 17 used in CI)
export JAVA_HOME=/path/to/jdk-17

# Debug build
./gradlew assembleDebug

# Run JVM unit tests
./gradlew testDebugUnitTest
```

### Signing a release build

The release build type reads signing credentials from environment variables:

| Variable            | Purpose                       |
| ------------------- | ----------------------------- |
| `KEYSTORE_FILE`     | Path to the release keystore  |
| `KEYSTORE_PASSWORD` | Keystore password             |
| `KEY_ALIAS`         | Key alias                     |
| `KEY_PASSWORD`      | Key password                  |

When these are absent the release variant is still built but not signed.

## Testing

- **JVM unit tests** (`app/src/test`) cover `MusicEngine` (frequency/MIDI conversion, all
  arrangements, procedural determinism) and `AIPianoTutor` (mode/hand/speed transitions, note
  matching, completion flow).
- **Instrumented tests** (`app/src/androidTest`) verify the home screen renders its search field and
  recommended-song cards.

```bash
./gradlew testDebugUnitTest            # JVM tests (no device)
./gradlew connectedDebugAndroidTest    # Instrumented tests (device/emulator)
```

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- Navigation 3 (`androidx.navigation3`)
- AndroidX SplashScreen, Lifecycle, Activity Compose
- minSdk 24 / targetSdk 36
