"""Pasa a la app la leccion 2 y los tres dibujos para elegir."""
import os
from PIL import Image, ImageFilter
R='C:/dev/lee-conmigo/app/src/main/res/drawable-nodpi/'
for n in range(1,11): Image.open(f'img/ruta{n:02d}.png').save(f'{R}ruta_{n:02d}.webp',quality=84,method=6)
k=2.7
def corta(f,x,y,w,n):
    h=w*300/700; Image.open(f'img/{f}.png').crop((int(x*k),int(y*k),int((x+w)*k),int((y+h)*k))).resize((1050,450),Image.LANCZOS).save(f'{R}tarjeta_{n}.webp',quality=88,method=6)
corta('situacion',0,352,560,'medicina'); corta('ruta01',70,428,420,'ruta'); corta('inicio',176,508,335,'libreta')
im=Image.open('img/inicio.png'); w,h=im.size; im.crop((0,0,w,int(h*.34))).filter(ImageFilter.GaussianBlur(14)).resize((1120,2000),Image.LANCZOS).save(R+'escena_elegir.webp',quality=82,method=6)
c=Image.new('RGB',(1050,1380)); [c.paste(Image.open(f'{R}tarjeta_{n}.webp'),(0,460*i)) for i,n in enumerate(('medicina','ruta','libreta'))]; c.save('img/_ver.png')
