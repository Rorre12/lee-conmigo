# Lee conmigo

App de Android para que personas adultas practiquen la lectura, sin internet y sin cuenta.

**Estado (14 de diciembre de 2026):** primera lección completa, con los 54 audios de la guía y reconocimiento de voz real (Vosk), sin internet. Falta probarla con personas.

| Carpeta | Qué hace |
|---|---|
| `contenido` | Lee y revisa la lección (`assets/contenido/*.json`). Ningún texto vive en las pantallas |
| `audio` | Voz guía y sonidos breves |
| `voz` | `MotorVoz`: lo único que la app sabe del reconocimiento |
| `evaluacion` | Compara lo leído con lo esperado, también por sílabas. Kotlin puro |
| `progreso` | Guarda el paso y las palabras practicadas; nada más |
| `ui` | `Sesion` (reglas), `Escena` (fondo y medidas), `Piezas`, `Pantallas`, `Tema`, `Iconos` |

Compilar sin internet: `./gradlew --offline assembleRelease` con `JAVA_HOME` en el JBR de Android Studio.
Pruebas: `bash herramientas/pruebas.sh`. Recorrido con fotos: `python herramientas/recorrido.py carpeta 1.3`.

## Fechas y créditos (para TRABAJO_PREVIO.md y CREDITOS.md)
- **12 dic 2026:** evaluación por sílabas, probada con la voz de Eliann en `C:\dev\prueba-entorno`.
- **14 dic 2026:** este proyecto. Idea, textos y elección del diseño: Eliann Grajales. Código, renders y sonidos: hechos con IA (Claude) bajo su dirección.
- Letras: Andika (SIL International) y Atkinson Hyperlegible Next (The Atkinson Hyperlegible Next Project Authors), licencia SIL OFL 1.1; el texto de cada licencia va en assets/fuentes.
- Voz de la guía: Adrián, de ElevenLabs, plan Starter. Los audios quedan fuera de la licencia abierta y del repositorio público.
- Reconocimiento de voz: Vosk 0.3.75 y modelo vosk-model-small-es-0.42 (Alpha Cephei, Apache 2.0); JNA 5.18.1 (Apache 2.0 o LGPL 2.1).
