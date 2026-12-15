# Lee conmigo: la etiqueta en la escena

Guía corta para que cualquier pantalla nueva se vea de la misma familia.

## Idea
La frase está impresa en la etiqueta de una caja real, sobre una mesa de madera, junto a una ventana. La luz empieza en la mañana (paso 1) y termina en el atardecer (paso 10): se nota el avance sin porcentajes.

## Medidas
- Se diseña en un lienzo de **390 de ancho**. En `Escena.kt`, 1 dp equivale a una unidad de ese lienzo en cualquier teléfono.
- Cara de la etiqueta: x 30, y 147, 330 x 343. Nada se sale de ahí.
- Arriba: regresar (20, 20) y bocina (306, 20), de 64. Tira de pasos de 166 x 32.
- Abajo: botón principal de 350 x 84, siempre en el mismo lugar. Secundario de 72.
- Todo lo que se toca mide 48 dp o más, también en un teléfono de 360 x 640.

- Al leer en voz alta, el micrófono es el botón principal. Mientras escucha, la etiqueta dice "Lea ahora".

## Color
| Uso | Valor |
|---|---|
| Botón principal, títulos | `#0F2F47` |
| Papel, botones secundarios | `#FFFAF0` |
| Acento, micrófono, calcomanía | `#F2A93B` |
| Texto que se lee | `#16202A` |
| Marcador mientras suena | `#F9CF82` |
| Se leyó (fondo y palomita) | `#DCEFFA`, `#0072B2` |
| Para practicar (fondo y bocina) | `#FBE7C2`, `#A86400` |

No hay rojo, taches, porcentajes, rachas, confeti ni mascotas. Cada color va con un ícono: nunca informa solo.

## Letra
- **Andika**: lo que la persona lee. **Atkinson Hyperlegible Next**: botones y avisos. Las dos con licencia OFL.
- Van en `app/src/main/assets/fuentes/`. Si no están, se usa la letra del sistema.

## Movimiento
- La luz cambia en 0.6 s y entra encima de la anterior; la tinta aparece en 0.32 s; el botón que sigue se hace grande y chico (decisión de Eliann, 14 dic) y nada más late a la vez; la calcomanía vuela en 0.46 s. Si el teléfono tiene las animaciones apagadas, no hay ninguna.
- El marcador recorre la palabra de izquierda a derecha, como quien subraya.

## Sonido
- Guía: `app/src/main/assets/audio/<clave>.ogg` (41 claves en `contenido/guia.json`). Si falta un audio, lo dice la voz del teléfono.
- Cuatro sonidos propios, hechos con `herramientas/sonidos.py`. Ninguno suena a error.

## Renders
`motor.py` (en la carpeta de diseño del proyecto) dibuja cada escena con trazado de luz en la tarjeta gráfica. Lienzo de 560 x 1000, con la pantalla en (85, 60), para cubrir teléfonos altos y anchos. `a_android.py` los pasa a WebP.

## Para quien no conoce la tecnología
- La guía nunca pide buscar un ícono ni una palabra: dice el color, el lugar y que se mueve, y eso late mientras lo nombra.
- Al abrir, habla primero. Si en 10 segundos nadie toca nada, repite qué hacer una vez.
- Una respuesta equivocada nunca se marca como buena.
