"""Crea los cuatro sonidos breves de la app con matemáticas (numpy). No usa audios de nadie."""
import numpy as np, subprocess, os, tempfile, wave
R=48000; D=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','app','src','main','res','raw')
t=lambda s:np.arange(int(R*s))/R
def nota(f,s,caida): # tono suave tipo marimba: fundamental y dos armónicos que se apagan antes
    x=t(s); y=np.sin(2*np.pi*f*x)*np.exp(-x*caida)+.22*np.sin(2*np.pi*f*3.93*x)*np.exp(-x*caida*3.2)+.10*np.sin(2*np.pi*f*2*x)*np.exp(-x*caida*1.6)
    return y*np.minimum(1,x/.006)
def mezcla(total,*n):
    y=np.zeros(int(R*total))
    for d,a,s in n: i=int(R*d); k=min(len(s),len(y)-i); y[i:i+k]+=a*s[:k]
    y*=np.minimum(1,(len(y)-np.arange(len(y)))/(R*.04)); return y/np.abs(y).max()*.8
def guardar(n,y):
    w=os.path.join(tempfile.gettempdir(),n+'.wav')
    with wave.open(w,'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(R); f.writeframes((y*32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg','-y','-v','error','-i',w,'-c:a','libvorbis','-q:a','4',os.path.join(D,n+'.ogg')],check=True); os.remove(w)
guardar('tono_abre',mezcla(.42,(0,.8,nota(523.25,.3,11)),(.12,1,nota(783.99,.3,10))))
guardar('tono_cierra',mezcla(.42,(0,.8,nota(783.99,.3,11)),(.12,1,nota(523.25,.3,10))))
guardar('acorde',mezcla(1.9,(0,.8,nota(261.63,1.8,2.6)),(.05,.7,nota(392.0,1.8,2.8)),(.10,.7,nota(523.25,1.8,3.0)),(.16,.45,nota(659.26,1.7,3.2))))
rng=np.random.default_rng(7); x=t(.16); r=rng.normal(size=len(x)); F=np.fft.rfft(r); fr=np.fft.rfftfreq(len(r),1/R); F*=np.exp(-((np.log2(np.maximum(fr,1)/2400))**2)/1.1); r=np.fft.irfft(F,len(r))
golpe=np.sin(2*np.pi*150*x)*np.exp(-x*60); guardar('papel',mezcla(.16,(0,1,r/np.abs(r).max()*np.exp(-x*38)*np.minimum(1,x/.004)),(.012,.7,golpe)))
