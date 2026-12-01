import pathlib, hashlib, urllib.parse, urllib.request, io, time
from PIL import Image
import cairosvg
from concurrent.futures import ThreadPoolExecutor
import json
NAMES=json.loads("{\"intermarche\":\"Intermarché_2009_logo.svg\",\"leclerc\":\"E.Leclerc_logo.svg\",\"auchan\":\"Auchan_Retail_logo.svg\",\"lidl\":\"Lidl-Logo.svg\",\"aldi\":\"Aldi_Logo_on_the_outside_of_shops.svg\",\"monoprix\":\"Monoprix_logo.svg\",\"casino\":\"Logo_of_Casino_Supermarchés.svg\",\"franprix\":\"Logo_Franprix_-_2015.svg\",\"decathlon\":\"Decathlon_-_logo_(France,_2024).svg\",\"intersport\":\"Intersport_logo.svg\",\"ikea\":\"Ikea_logo.svg\",\"leroymerlin\":\"Leroy_Merlin_-_logo_(France,_1995-).svg\",\"castorama\":\"Castorama_-_logo_(France,_2014-).svg\",\"boulanger\":\"Boulanger_logo.svg\",\"fnac\":\"Fnac_Logo.svg\",\"darty\":\"Darty_Logo.svg\",\"sephora\":\"Sephora_logo.svg\",\"yvesrocher\":\"Yves_Rocher_logo.svg\",\"picard\":\"Picard_Surgelés_Logo26.png\",\"action\":\"Action_(store)_logo.svg\",\"mcdonalds\":\"McDonald's_SVG_logo.svg\"}")
OUT=pathlib.Path("app/src/main/assets/logos")
OUT.mkdir(parents=True,exist_ok=True)
UA="SyncCartes/1.1 (https://github.com/Chasmet/Carte-magasin-; bundled retail logo attribution)"
def get(pair):
    key,name=pair
    h=hashlib.md5(name.encode()).hexdigest()
    url="https://upload.wikimedia.org/wikipedia/commons/"+h[0]+"/"+h[:2]+"/"+urllib.parse.quote(name)
    for attempt in range(2):
        try:
            with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":UA}),timeout=20) as resp:
                data=resp.read(3000000)
            if name.endswith(".svg"):
                data=cairosvg.svg2png(bytestring=data,output_width=400,output_height=240)
            im=Image.open(io.BytesIO(data)).convert("RGBA")
            im.thumbnail((400,240))
            im.save(OUT/(key+".png"))
            print("Logo OK:",key,flush=True)
            return key,"https://commons.wikimedia.org/wiki/File:"+urllib.parse.quote(name)
        except Exception as e:
            print("Logo indisponible:",key,str(e),flush=True)
            time.sleep(2)
    return key,None
with ThreadPoolExecutor(max_workers=3) as pool:
    results=list(pool.map(get,NAMES.items()))
(OUT/"credits.txt").write_text("\n\n".join(k+": "+u+" (voir auteur et licence sur la fiche; conversion PNG)" for k,u in results if u),encoding="utf-8")
missing=[k for k,u in results if not u]
print("Logos intégrés:",len(results)-len(missing),"Manquants:",missing)
if "intermarche" in missing:
    raise SystemExit("Logo Intermarché demandé indisponible : ne pas publier.")
