"""Toma de Descargas los audios nuevos, los transcribe, los compara con guia.json y los pasa a la app.
uso: python audios.py "fecha y hora desde la que son nuevos"   Si hay clave.1.mp3, es una repetición y gana."""
import datetime, json, os, re, shutil, subprocess, sys, unicodedata
import numpy as np
from faster_whisper import WhisperModel
APP = 'C:/dev/lee-conmigo/app/src/main/assets/'
# Copia de trabajo de los audios, fuera del repositorio: tienen su propia licencia.
FIN = os.environ.get('LEE_AUDIOS', os.path.expanduser('~/lee-conmigo-audios/')).rstrip('/') + '/'
BAJ = os.path.expanduser('~/Downloads/')
desde = datetime.datetime.fromisoformat(sys.argv[1]).timestamp()
t = json.load(open(APP + 'contenido/guia.json', encoding='utf-8'))['textos']
n = lambda x: ' '.join(re.findall(r'\w+', ''.join(c for c in unicodedata.normalize('NFD', x.lower()) if not unicodedata.combining(c))))
pcm = lambda f: np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f, '-ac', '1', '-ar', '16000', '-f', 'f32le', '-'], capture_output=True).stdout, np.float32)
m = None
ok = 0
for k in t:
    v = [f for f in (f'{BAJ}{k}.1.mp3', f'{BAJ}{k}.mp3') if os.path.exists(f) and os.path.getmtime(f) >= desde]
    if not v or (os.path.exists(FIN + k + '.mp3') and os.path.getmtime(FIN + k + '.mp3') >= os.path.getmtime(v[0])): continue
    m = m or WhisperModel('large-v3', device='cpu', compute_type='int8')
    s = list(m.transcribe(pcm(v[0]), language='es', beam_size=5, word_timestamps=True)[0])
    dice = ' '.join(x.text.strip() for x in s)
    if n(dice) == n(t[k]): ok += 1
    else: print('REVISAR', k, '| debe:', t[k], '| oye:', dice)
    if 'frase' in k: print(k, [(w.word.strip(), round(float(w.start), 2), round(float(w.end), 2)) for x in s for w in x.words])
    shutil.copy2(v[0], FIN + k + '.mp3')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', v[0], '-af', 'adelay=60:all=1,apad=pad_dur=0.1', '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', f'{APP}audio/{k}.ogg'], check=True)
print('iguales al guion:', ok, '| faltan:', [k for k in t if not os.path.exists(f'{APP}audio/{k}.ogg')])
