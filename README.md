# Lee conmigo — "Read with me"

**An offline Android app where adults who are learning to read can practice reading aloud, with no one watching, no account and no internet.**

*Leer en español: [README.es.md](README.es.md)*

<p>
<img src="docs/capturas/1-inicio.jpg" width="150" alt="Home screen">
<img src="docs/capturas/2-frase.jpg" width="150" alt="A sentence printed on a medicine box">
<img src="docs/capturas/3-armar.jpg" width="150" alt="Swapping a syllable to build a new word">
<img src="docs/capturas/5-lectura.jpg" width="150" alt="Result after reading aloud">
<img src="docs/capturas/6-elegir.jpg" width="150" alt="Choosing what to practice">
</p>

## The barrier

An adult who is learning to read usually practices alone. Nobody hears them read, so nobody tells them whether they got it right, and asking for help can be embarrassing. Most reading apps expect the user to already read the menus, to have a data plan and to create an account.

Lee conmigo removes those barriers for one specific moment: **practicing everyday sentences out loud and knowing, privately, whether the phone understood them.**

## What it does

- **Everyday sentences, not school exercises.** Each lesson is a real situation: *"Tome la medicina"* (take the medicine) printed on a medicine box, and *"Tome la ruta"* (take the bus route) on a bus-stop sign.
- **A voice guides every step.** The app speaks first; nobody has to read instructions. When the voice says "tap the blue button", that button grows and shrinks.
- **It listens for real, offline.** Speech recognition runs on the phone with [Vosk](https://alphacephei.com/vosk/). The audio is processed in memory and never saved or sent anywhere. The app does not even request the internet permission.
- **Reading by syllables counts.** If someone reads "to… me… la… me… di… ci… na", the app treats it as reading, says so, and plays the sentence joined together.
- **It never says "wrong".** There are no red marks, scores or streaks. A word that was not read correctly is marked "to practice", and it comes back in the next lesson or from the notebook.
- **Words are built from parts.** Lesson 1 swaps the last syllable (tome → toma); lesson 2 swaps the first one (ruta → meta), reusing a syllable the learner already knows.
- **Free path.** The first time, it goes straight to lesson 1. After that, three big pictures (the medicine, the route, my notebook) can be chosen in any order; each picture has a speaker button that says what it is about.
- **Can be used without speaking.** Every reading step has a "continue without speaking" option, with a listen-and-tap alternative.
- **The microphone permission is practiced first.** Android asks with a text dialog that a non-reader cannot read. The app first shows a drawn copy of that dialog, *with the exact words of that phone's own dialog*, and a hand pointing to the right button.
- **Designed for older adults:** touch targets of 48 dp or more, it works with text at 200 %, the screen stays on, and if the volume is very low it raises it to 30 % once and explains how to raise it more.

## For judges: how to try it

1. Download `LeeConmigo.apk` from the [Releases](../../releases) page and install it on an Android phone (Android 8 or newer). You may need to allow installing apps from your browser.
2. Turn on **airplane mode**: everything works offline.
3. On the home screen, tap **"English captions"** (top left). English subtitles of everything the voice says will appear at the top.
4. Tap the blue button and follow the voice. When it asks you to read, read the Spanish sentence aloud: *"Tome la medicina"* sounds roughly like *TOH-meh lah meh-dee-SEE-nah*.

If you cannot install it, the video in the Devpost submission shows the full flow.

## How it is built

| Part | What it does | Where |
|---|---|---|
| Lessons | Sentences, words and syllables in JSON; the app refuses to start if a lesson is inconsistent | `app/src/main/assets/contenido/` |
| Guide voice | Plays a recorded clip for each instruction; falls back to the phone's text-to-speech | `audio/GuiaHablada.kt` |
| Speech recognition | Vosk with a small grammar per lesson (only the words of that lesson plus look-alike words) | `voz/MotorVosk.kt` |
| Evaluation | Compares what was heard with the sentence, joins syllables, never marks reading by syllables as an error. Pure Kotlin | `evaluacion/` |
| Session rules | Everything that happens on each tap, without drawing anything; fully unit-tested | `ui/Sesion.kt` |
| Screens | Jetpack Compose over 3D scenes rendered with a small path tracer written for this project | `ui/`, `diseno/motor.py` |

The interface, code comments and identifiers are in Spanish because the app is for Spanish speakers.

**Tests:** 98 unit tests of the rules and evaluation, plus on-device tests that run the real Vosk model over recordings. `bash herramientas/pruebas.sh` runs them all; `herramientas/recorrido.py` walks through every screen on an emulator and checks touch-target sizes.

**Build:** open the project in Android Studio, or run `./gradlew assembleRelease`. The guide-voice recordings are **not** in this repository (see Credits); without them, the app uses the phone's text-to-speech.

## What it is not (yet)

- It does not teach someone to read from zero. It is a place to **practice** what is being learned, ideally alongside a teacher or family member.
- It has two lessons. The lesson format is ready for more.
- It has been tested by its author on a Redmi Note 9S (Android 10) and on an Android emulator. Testing with adult learners is the next step; results will be added here, and no accuracy figures are claimed.
- Speech recognition of isolated syllables is imperfect: in our tests the small Spanish model often hears "ta" as "da".

## Credits and AI use

See [CREDITS.md](CREDITS.md). In short: created and directed by **Eliann Grajales** (idea, lessons, design, product decisions and device testing); programmed with the help of Claude (Anthropic), an AI assistant; **guide voice by ElevenLabs** ("Adrián" voice); speech recognition by Vosk. The development timeline is in [BITACORA.md](BITACORA.md).

## License

Code: [Apache 2.0](LICENSE). Lesson texts (`assets/contenido/*.json`): CC BY 4.0. Fonts and the Vosk model keep their own licenses (see CREDITS.md).
