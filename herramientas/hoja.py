"""Junta las fotos de un recorrido en hojas de contacto. uso: python hoja.py carpeta [por_hoja] [alto]"""
import os, sys
from PIL import Image
d=sys.argv[1]; k=int(sys.argv[2]) if len(sys.argv)>2 else 14; h=int(sys.argv[3]) if len(sys.argv)>3 else 780
f=sorted(x for x in os.listdir(d) if x.endswith('.png') and x[0].isdigit())
for j in range(0,len(f),k):
    im=[Image.open(f'{d}/{x}').convert('RGB') for x in f[j:j+k]]; im=[i.resize((i.width*h//i.height,h),Image.LANCZOS) for i in im]; c=(len(im)+1)//2 if len(im)>7 else len(im); w=im[0].width+8
    H=Image.new('RGB',(w*c,(h+8)*(2 if len(im)>7 else 1)),(20,20,20))
    for n,i in enumerate(im): H.paste(i,(n%c*w,n//c*(h+8)))
    H.save(f'{d}/_hoja{j//k+1}.png')
