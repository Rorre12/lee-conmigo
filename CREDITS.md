# Credits / Créditos

## Creator
**Eliann Grajales** created and directed Lee conmigo:
- the idea and the problem it addresses: adults practicing reading alone, offline and without being judged;
- the lessons and every text the app says, reviewed and approved line by line;
- the design, chosen and refined from several proposals over several rounds;
- every product decision, including the ones that shaped the app most: practicing the microphone permission with a drawn copy of the dialog and a pointing hand, a free path between lessons instead of a fixed sequence, a single home button, a speaker on each picture so the menu can grow, buttons that grow and shrink when the voice names them, a spoken welcome, raising the volume when it is too low, and never marking a wrong answer as right;
- all testing on a real phone, where he found most of the bugs that were fixed;
- producing, listening to and choosing the 98 guide-voice recordings, including writing phonetic spellings (IPA) where the voice mispronounced a word.

## Tools
- **Claude (Anthropic)**, an AI assistant, was the programming tool: it wrote the code, the automated tests and the 3D renderer following Eliann's instructions and feedback. This is declared as the AccessED Hacks rules require.

## Third-party components
| Component | Author | License | Where |
|---|---|---|---|
| Vosk Android 0.3.75 | Alpha Cephei | Apache 2.0 | Gradle dependency |
| vosk-model-small-es-0.42 | Alpha Cephei | Apache 2.0 (per alphacephei.com/vosk/models) | `app/src/main/assets/modelo-es/` |
| JNA 5.18.1 | JNA project | Apache 2.0 or LGPL 2.1 | Gradle dependency |
| Andika | SIL International | SIL Open Font License 1.1 | `app/src/main/assets/fuentes/` (license file included) |
| Atkinson Hyperlegible Next | The Atkinson Hyperlegible Next Project Authors | SIL Open Font License 1.1 | `app/src/main/assets/fuentes/` (license file included) |
| AndroidX, Jetpack Compose, Kotlin | Google, JetBrains | Apache 2.0 | Gradle dependencies |

## Guide voice
**All the voice you hear in the app is by [ElevenLabs](https://elevenlabs.io)**: the voice "Adrián – Warm & Natural Spanish Narrator", generated with ElevenLabs text-to-speech (model Eleven v4) on a paid Starter plan. Thank you to ElevenLabs and to the creator of the Adrián voice. **These recordings are not part of this repository and are not covered by its open licenses.** They are included only inside the APK published in Releases. Without them, the app uses the phone's own text-to-speech.

## Original assets
The 3D scenes (table, mug, notebook, medicine box, bus, bus-stop sign), the icons and the four short sound effects were made for this project (`diseno/motor.py`, `herramientas/sonidos.py`) and are under the same Apache 2.0 license as the code.

## No personal data
The lessons use invented examples only. The app stores just the step reached and the words practiced, on the phone. It never stores names, voices or what was said.
