"""Generate the Play Store assets from the approved app icon, without third-party logos."""
from pathlib import Path
import io
import xml.etree.ElementTree as ET
from xml.sax.saxutils import quoteattr
import cairosvg
from PIL import Image, ImageDraw, ImageFont

a = "{http://schemas.android.com/apk/res/android}"
root = ET.parse("app/src/main/res/drawable/ic_launcher.xml").getroot()
svg = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">']
for p in root.findall("path"):
    attrs = {"d": p.attrib[a+"pathData"]}
    fill = p.get(a+"fillColor", "#000000")
    attrs["fill"] = "none" if fill == "#00000000" else fill
    for android, css in [("strokeColor","stroke"),("strokeWidth","stroke-width"),("strokeLineCap","stroke-linecap"),("strokeLineJoin","stroke-linejoin")]:
        if a+android in p.attrib:
            attrs[css] = p.attrib[a+android]
    svg.append("<path " + " ".join(k+"="+quoteattr(v) for k,v in attrs.items()) + "/>")
svg.append("</svg>")
data = "".join(svg).encode()
out = Path("play-store/assets")
out.mkdir(parents=True, exist_ok=True)
icon = Image.open(io.BytesIO(cairosvg.svg2png(bytestring=data, output_width=512, output_height=512))).convert("RGBA")
background = Image.new("RGBA", (512,512), "#03434D")
background.alpha_composite(icon)
background.save(out/"icon-512.png")
banner = Image.new("RGB",(1024,500))
d = ImageDraw.Draw(banner)
for x in range(1024):
    t = x/1023
    d.line((x,0,x,500),fill=(int(5+3*t), int(52+24*t),int(64+18*t)))
mark = icon.resize((310,310),Image.Resampling.LANCZOS)
banner.paste(mark,(58,95),mark)
font_dir=Path("/usr/share/fonts/truetype/dejavu")
def font(name,size):
    return ImageFont.truetype(str(font_dir/name),size)
def line(y,text,size,weight="Bold",color="#FFFFFF"):
    f=font("DejaVuSans-"+weight+".ttf",size) if weight!="Regular" else font("DejaVuSans.ttf",size)
    box=d.textbbox((0,0),text,font=f)
    assert box[2]-box[0]<=610, (text,box)
    d.text((391,y),text,font=f,fill=color)
line(81,"Sync",68,color="#DDF5F5")
line(170,"Toutes vos cartes",46)
line(232,"au même endroit",46)
line(331,"Gratuit · Hors ligne",28,"Regular", "#C9F0EA")
line(373,"Sans publicité",28,"Regular","#C9F0EA")
banner.save(out/"feature-graphic-1024x500.png")
for path in out.glob("*.png"):
    print(path, Image.open(path).size, path.stat().st_size)
assert Image.open(out/"icon-512.png").size == (512,512)
assert (out/"icon-512.png").stat().st_size <= 1024*1024
assert Image.open(out/"feature-graphic-1024x500.png").size == (1024,500)
