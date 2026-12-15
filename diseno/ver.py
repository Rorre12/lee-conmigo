import sys; from PIL import Image
n=sys.argv[1].split(','); h=int(sys.argv[2]) if len(sys.argv)>2 else 800; a=[Image.open(f'img/{x}.png') for x in n]; a=[i.resize((i.width*h//i.height,h),Image.LANCZOS) for i in a]
c=Image.new('RGB',(sum(i.width+8 for i in a),h)); x=0
for i in a: c.paste(i,(x,0)); x+=i.width+8
c.save('img/_ver.png')
