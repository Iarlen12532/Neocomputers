from PIL import Image
import colorsys, sys, os
SRC="./oc_extraido/assets/opencomputers/textures/blocks/"
DST="./src/main/resources/assets/neocomputers/textures/block/"
def tone(im, lift=0.15, gain=1.02, tint=(0.97,1.0,1.05)):
    im=im.convert("RGBA"); px=im.load()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,a=px[x,y]
            h,s,v=colorsys.rgb_to_hsv(r/255,g/255,b/255)
            if s>0.25:                       # LEDs / cores: manter, so mais vivos
                v=min(1,v*1.1+0.05)
                r2,g2,b2=colorsys.hsv_to_rgb(h,s,v)
            elif v<0.09:                      # preto da tela/baias: so um toque azul-esverdeado
                r2,g2,b2=r/255*0.9,g/255*1.1+0.015,b/255*1.2+0.03
            else:
                L=min(1,lift+v*gain)
                r2,g2,b2=L*tint[0],L*tint[1],L*tint[2]
            px[x,y]=(int(min(1,r2)*255),int(min(1,g2)*255),int(min(1,b2)*255),a)
    return im
jobs={ "computer_case_front":"case_front","computer_case_side":"case_side","computer_case_top":"case_top",
       "computer_case_back":"case_back","monitor_front":"screen/f","monitor_back":"screen/b","keyboard_top":"keyboard"}
os.makedirs(DST,exist_ok=True)
for old in os.listdir(DST): os.remove(DST+old)
out={}
for dst,src in jobs.items():
    im=tone(Image.open(SRC+src+".png")); im.save(DST+dst+".png"); out[dst]=im
# lado do teclado: cor lisa tirada do corpo do teclado
c=out["keyboard_top"].getpixel((1,5)); 
Image.new("RGBA",(16,16),c).save(DST+"keyboard_side.png")
for n,im in list(out.items())+[("ks",Image.open(DST+"keyboard_side.png"))]:
