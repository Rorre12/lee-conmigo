# Development log / Bitácora

AccessED Hacks asks participants to identify work created during the event and distinguish it from pre-existing work. The submission period, according to the event schedule, runs from **October 17 to December 20, 2026**. Everything below happened inside that period. Dates are in Mexico City time.

| Date (2026) | What was done |
|---|---|
| Dec 3 | Registered for AccessED Hacks. |
| Dec 9 | Chose the idea: a reading-practice app for adults, offline. Read the rules. |
| Dec 10 | First draft of the lesson texts and the guide script. Plan for the week. |
| Dec 11–12 | Compared text-to-speech voices; chose ElevenLabs "Adrián" after a blind listening test. |
| Dec 12 | **Feasibility probe** (a separate throwaway app, not included here): Vosk speech recognition with a small grammar on a Redmi Note 9S, reading by syllables, timing and memory. Its evaluation code (sentence matching and syllable joining) was later copied into this project. |
| Dec 13–14 (night) | Design: five visual proposals, two rounds; Eliann chose "the label in the scene" and asked to combine the best of two proposals. 3D renderer and renders. First version of this app with simulated speech recognition. |
| Dec 14 | Eliann tested every version on his Redmi and directed each change. From his feedback: the first reading screen, the 3D notebook and home scene, the voice prompts. 54 guide recordings. Spoken welcome, pulsing buttons, idle reminder. Microphone-permission practice (his idea). Volume check. **Real Vosk recognition connected.** Lesson 2 ("Tome la ruta") with its own 3D street scene, a free path between lessons, review of words that were hard, the notebook with check marks, a single home button with a speaker per picture, English captions for judges. |
| Dec 16–17 | **Test with two adults who already read** (aged 26 and 55), with their permission and with made-up practice sentences. The voice check agreed with their reading in 43 of 44 attempts. From what they said and did, version 0.9.2: praise only plays when every word was heard (otherwise "Almost, one word was not heard well"); the first time "Read again" and "Continue" appear, the voice explains each one; repeating a finished lesson plays its instructions again. Four new guide recordings. Fixed a rare crash when the microphone was released before it started. |

## Next
- Test with adults who are learning to read, together with a literacy teacher.
- A short tour of the main buttons at the start, suggested by the 55-year-old tester.
- Demo video in English.

The full step-by-step log, with every bug found and fixed, is kept in the author's notes.
