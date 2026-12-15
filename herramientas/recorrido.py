"""Recorre la app en el emulador tocando por texto (uiautomator) y guarda una foto de cada pantalla.
uso: python recorrido.py carpeta [tamano_de_letra]
También revisa que cada control mida 48 dp o más y que nada quede fuera de la pantalla."""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

ADB = os.path.join(os.environ['LOCALAPPDATA'], 'Android', 'Sdk', 'platform-tools', 'adb.exe')
APP = 'com.leeconmigo.app'
CARPETA = sys.argv[1]
LETRA = sys.argv[2] if len(sys.argv) > 2 else '1.0'
os.makedirs(CARPETA, exist_ok=True)
fallas = []


def adb(*a, bruto=False):
    r = subprocess.run([ADB, *a], capture_output=True)
    return r.stdout if bruto else r.stdout.decode('utf-8', 'replace')


def arbol():
    for _ in range(6):
        x = adb('exec-out', 'uiautomator', 'dump', '--compressed', '/dev/tty', bruto=True).decode('utf-8', 'replace')
        i, j = x.find('<?xml'), x.rfind('</hierarchy>')
        if i >= 0 and j > 0:
            return ET.fromstring(x[i:j + 12])
        time.sleep(.6)
    raise SystemExit('uiautomator no respondió')


def caja(n):
    return list(map(int, re.findall(r'-?\d+', n.get('bounds'))))


def dice(n):
    """Lo que leería TalkBack: su texto o el de sus hijos."""
    return ' '.join(t for m in n.iter() for t in (m.get('text'), m.get('content-desc')) if t)


def toca(texto, espera=1.0, cual=0):
    for _ in range(5):
        n = [n for n in arbol().iter('node') if n.get('clickable') == 'true' and texto == dice(n)]
        if len(n) > cual:
            a, b, c, d = caja(n[cual])
            adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2))
            time.sleep(espera)
            return
        time.sleep(.5)
    print('NO ENCONTRÉ', texto, '| hay:', [dice(n) for n in arbol().iter('node') if n.get('clickable') == 'true'])
    raise SystemExit(1)


def foto(nombre, revisa=True):
    open(f'{CARPETA}/{nombre}.png', 'wb').write(adb('exec-out', 'screencap', '-p', bruto=True))
    if not revisa:
        return
    dens = int(re.findall(r'\d+', adb('shell', 'wm', 'density'))[-1]) / 160
    w, h = map(int, re.findall(r'\d+', adb('shell', 'wm', 'size'))[-2:])
    for n in arbol().iter('node'):
        if n.get('package') != APP or n.get('clickable') != 'true':
            continue
        a, b, c, d = caja(n)
        if min(c - a, d - b) / dens < 47.5:
            fallas.append(f'{nombre}: "{dice(n)}" mide {(c - a) / dens:.0f} x {(d - b) / dens:.0f} dp')
        if a < 0 or b < 0 or c > w or d > h:
            fallas.append(f'{nombre}: "{dice(n)}" se sale')
        if not dice(n):
            fallas.append(f'{nombre}: control sin nombre en {caja(n)}')


adb('shell', 'settings', 'put', 'system', 'font_scale', LETRA)
adb('shell', 'pm', 'clear', APP)
adb('shell', 'am', 'start', '-W', '-n', f'{APP}/.MainActivity', '--ez', 'fingir', 'true')
time.sleep(2.5)
def lee(boton, nombre):
    toca(boton, 1.6); foto(nombre + '-escucha', False); time.sleep(4.6); foto(nombre + '-resultado')


foto('00-inicio')
toca('Comenzar', 1.2); foto('02-paso1'); toca('Seguir', 1.2); foto('03-paso2'); toca('Escuchar', .7); foto('04-paso2-sonando', False)
for n in (3, 4, 5, 6): toca('Seguir'); foto(f'{n + 2:02d}-paso{n}')
toca('ma', 1.2); foto('09-paso6-armada'); toca('Seguir'); foto('10-paso7')
toca('Leer en voz alta', 1.2); foto('11-permiso'); toca('While using the app', 9); foto('12-aviso-android', False)
for n in arbol().iter('node'):
    if 'foreground' in (n.get('resource-id') or ''):
        a, b, c, d = caja(n); adb('shell', 'input', 'tap', str((a + c) // 2), str((b + d) // 2)); break
time.sleep(1.5); lee('Leer en voz alta', '13-paso7')
toca('Seguir', 1.2); foto('15-paso8'); toca('meto', .8); foto('16-paso8-otra'); toca('toma', .8); foto('17-paso8-bien')
toca('Seguir', 1.2); foto('18-paso9'); lee('Leer', '19-paso9'); toca('Seguir', 1.2); foto('21-paso10')
toca('Terminar', 1.3); foto('30-elegir'); toca('Oír: La ruta', 1); foto('30b-nombre', False)
toca('La ruta', 1.3); foto('31-repaso-medicina'); lee('Leer en voz alta', '32-repaso'); toca('Seguir', 1.3); foto('33-ruta1')
for n in (2, 3, 4, 5, 6): toca('Seguir', 1.1); foto(f'{32 + n}-ruta{n}')
toca('me', 1.2); foto('39-ruta6-armada'); toca('Seguir'); lee('Leer en voz alta', '40-ruta7'); toca('Seguir', 1.2); foto('42-ruta8')
toca('Salir y elegir otra cosa', 1.2); foto('43-elegir-casita'); toca('La ruta', 1.2); foto('44-retoma'); toca('meta', .8)
toca('Seguir', 1.2); lee('Leer', '45-ruta9'); toca('Seguir', 1.2); foto('47-ruta10'); toca('Terminar', 1.3); foto('48-elegir-fin')
toca('Mi libreta', 1.2); foto('49-libreta'); toca('Repasar', 1.2); foto('50-repaso'); toca('Regresar'); toca('Regresar', 1.2); foto('51-inicio')
toca('Seguir'); toca('Mi libreta'); toca('Borrar mis avances'); foto('52-borrar'); toca('Borrar'); foto('53-borrado')
print('FALLAS:', *(fallas or ['ninguna']), sep='\n  ')
