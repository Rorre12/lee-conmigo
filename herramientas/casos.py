"""Casos difíciles en el emulador: retomar tras un cierre a la fuerza, negar el permiso, atrás, modo avión e ir al fondo."""
import sys, time
sys.argv = [sys.argv[0], sys.argv[1], '1.0', 'solo']
src = open(__file__.replace('casos.py', 'recorrido.py'), encoding='utf-8').read().split("adb('shell', 'settings'")[0]
exec(src)
def hay(t): return any(t in dice(n) for n in arbol().iter('node') if n.get('package') == APP)
def revisa(que, ok): print(('BIEN   ' if ok else 'FALLA  ') + que)
def abre(): adb('shell', 'am', 'start', '-W', '-n', f'{APP}/.MainActivity', '--ez', 'fingir', 'true'); time.sleep(1.5)
adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'enable'); adb('shell', 'pm', 'clear', APP); abre()
revisa('abre en modo avión', hay('Comenzar'))
toca('Comenzar'); [toca('Seguir') for _ in range(3)]; revisa('está en el paso 4', hay('Paso 4 de 10'))
adb('shell', 'am', 'force-stop', APP); abre(); revisa('tras el cierre vuelve al inicio', hay('Seguir'))
toca('Seguir'); toca('La medicina'); revisa('retoma en el paso 4', hay('Paso 4 de 10'))
adb('shell', 'input', 'keyevent', 'BACK'); time.sleep(.8); revisa('atrás va al paso 3', hay('Paso 3 de 10'))
[toca('Seguir') for _ in range(4)]; toca('Seguir sin hablar'); toca('Seguir'); revisa('llega al paso 9', hay('Paso 9 de 10'))
toca('Leer'); revisa('pide permiso', hay('Su voz no se guarda')); foto('c1-permiso'); toca('While using the app', 9)
def niega():
    for n in arbol().iter('node'):
        if (n.get('resource-id') or '').endswith('deny_button') or (n.get('resource-id') or '').endswith('deny_and_dont_ask_again_button'): a, b, c, d = caja(n); adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); return
niega(); time.sleep(1.5); revisa('negado una vez: ofrece practicar de nuevo', hay('Su voz no se guarda')); toca('While using the app', 9); niega()
time.sleep(1.5); revisa('negado: sigue con tres palabras', hay('cocina') and hay('medida')); foto('c2-negado')
toca('cocina', .6); toca('medida', .8); foto('c3-dos-intentos'); toca('Seguir'); revisa('termina sin micrófono', hay('Palabra nueva'))
adb('shell', 'pm', 'grant', APP, 'android.permission.RECORD_AUDIO'); abre()
toca('Regresar'); toca('Leer', 1.5); adb('shell', 'input', 'keyevent', 'HOME'); time.sleep(5); abre()
revisa('al volver del fondo no sigue escuchando', hay('Ahora no puedo hablar'))
toca('Regresar'); adb('shell', 'input', 'tap', '540', '2150'); adb('shell', 'input', 'tap', '540', '2150'); time.sleep(1); revisa('toques rápidos no brincan de más', hay('Paso 9 de 10') or hay('Paso 10 de 10'))
print('crashes:', adb('logcat', '-d', '-b', 'crash').count(APP)); print('permisos:', [l.strip() for l in adb('shell', 'dumpsys', 'package', APP).splitlines() if 'INTERNET' in l] or 'sin INTERNET')
adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'disable')
