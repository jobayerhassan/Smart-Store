"""Find Commons photo candidates for missing catalog SKUs, and build a manual review gallery.
No database connection. A candidate is not an approved product image.
"""
import argparse, html, json, re, time, urllib.parse, urllib.request, urllib.error
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CATALOG = ROOT / 'android/app/src/main/assets/catalog.json'
CACHE = ROOT / 'photo-review-cache.json'
GALLERY = ROOT / 'Photo-Review.html'
API = 'https://commons.wikimedia.org/w/api.php'
UA = 'SmartStorePhotoReview/1.0 (https://github.com/jobayerhassan/Smart-Store; manual educational catalog photo review)'


def groups(products):
    out = {}
    for p in products:
        if str(p.get('image_url') or '').strip():
            continue
        brand = p.get('brand') or ''
        base = p.get('product_name') or p['name']
        generic = brand.casefold() in ('', 'unbranded', 'fresh market', 'local market')
        key = json.dumps([base if generic else p['name'], brand, p.get('category'), p.get('subcategory'), '' if generic else p.get('unit')], ensure_ascii=False)
        if key not in out:
            out[key] = {'key': key, 'query': base if generic else f"{brand} {p['name']}", 'generic': generic, 'category': p.get('subcategory',''), 'rows': []}
        out[key]['rows'].append({k: p.get(k,'') for k in ('id','sku','name','brand','unit')})
    return list(out.values())


def plain(s):
    return html.unescape(re.sub(r'<[^>]*>', '', str(s or ''))).strip()[:1000]


def candidates(result):
    output = []
    for page in result.get('query', {}).get('pages', []):
        ii = (page.get('imageinfo') or [{}])[0]
        if ii.get('mime') not in ('image/jpeg', 'image/png', 'image/webp'):
            continue
        md = ii.get('extmetadata') or {}
        get = lambda k: plain(md.get(k,{}).get('value',''))
        license = get('LicenseShortName')
        if not re.fullmatch(r'(?:CC BY(?:-SA)? [1-4]\.0|CC0(?: 1\.0)?|Public domain)',license,re.I):
            continue
        if get('Restrictions') or re.search(r'\b(?:logo|diagram|illustration|icon|map|drawing|symbol)\b',page.get('title',''),re.I):
            continue
        author = get('Artist') or get('Credit')
        url, source = ii.get('thumburl',''), ii.get('descriptionurl','')
        if not author or urllib.parse.urlparse(url).hostname != 'upload.wikimedia.org' or urllib.parse.urlparse(source).hostname != 'commons.wikimedia.org' or not url.startswith('https://') or not source.startswith('https://'):
            continue
        output.append({'url':url,'source':source,'credit':author,'license':license,'license_url':get('LicenseUrl'),'title':page.get('title','')})
    return output


def lookup(query):
    params = {'action':'query','generator':'search','gsrnamespace':6,'gsrlimit':5,'gsrsearch':query+' filetype:bitmap','prop':'imageinfo','iiprop':'url|mime|extmetadata','iiurlwidth':330,'iiextmetadatafilter':'Artist|Credit|LicenseShortName|LicenseUrl|Restrictions','format':'json','formatversion':2,'maxlag':5}
    req = urllib.request.Request(API+'?'+urllib.parse.urlencode(params),headers={'User-Agent':UA,'Accept':'application/json'})
    for attempt in range(2):
        try:
            with urllib.request.urlopen(req,timeout=20) as response:
                data=json.load(response)
            if 'error' in data:
                if data['error'].get('code')=='maxlag' and attempt==0:
                    time.sleep(10); continue
                raise RuntimeError(str(data['error']))
            return candidates(data)
        except urllib.error.HTTPError as e:
            if e.code in (429,503) and attempt==0:
                raw=e.headers.get('Retry-After','10'); time.sleep(min(120,max(10,int(raw) if raw.isdigit() else 30))); continue
            raise
    raise RuntimeError('Search temporarily unavailable')


def generate_gallery(items, cache):
    data = json.dumps([{**g,'candidates':cache.get(g['key'],[])} for g in items],ensure_ascii=False).replace('<','\\u003c').replace('\u2028','\\u2028').replace('\u2029','\\u2029')
    return '''<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Smart Store photo review</title>
<style>body{font:16px system-ui;margin:0;background:#f5f7f5;color:#16382d}header{position:sticky;top:0;background:white;padding:18px;border-bottom:1px solid #ddd;z-index:1}main{max-width:1150px;margin:auto;padding:20px}article{background:white;border:1px solid #ddd;border-radius:10px;margin:15px 0;padding:15px}h2{font-size:18px}p{line-height:1.5}button,input{font:inherit;padding:8px}button{background:#217b56;color:white;border:0;border-radius:5px;cursor:pointer}section{display:flex;gap:12px;flex-wrap:wrap}.candidate{width:200px;border:1px solid #ddd;padding:10px;overflow-wrap:anywhere}.candidate img{width:100%;height:150px;object-fit:contain;background:#f7f7f7}small{display:block;color:#53655b}a{color:#176b45}label{display:block;margin:7px 0}</style>
<header><b>Smart Store · Missing product photos</b><p>Choose a photograph only after checking the actual product, variety, brand and pack. Generic reference photos are not exact retail packaging. No automatic approval. Export updates only empty image URLs.</p><input id="filter" placeholder="Filter by name or category"><button id="export">Export selected photos as SQL</button> <span id="count"></span></header><main id="list"></main>
<script>const groups = '''+data+''';
const selected=new Map();const list=document.getElementById('list');const count=document.getElementById('count');
function elem(tag,txt,parent){let n=document.createElement(tag);if(txt)n.textContent=txt;if(parent)parent.append(n);return n;}
function link(parent,txt,url){let a=elem('a',txt,parent);a.href=url;a.target='_blank';a.rel='noopener noreferrer';return a;}
function update(){count.textContent=selected.size+' groups selected';}
function render(){list.replaceChildren();let f=document.getElementById('filter').value.toLowerCase();for(const g of groups){if(!JSON.stringify([g.query,g.category]).toLowerCase().includes(f))continue;let a=elem('article','',list);elem('h2',g.query,a);elem('small',g.category+' · '+g.rows.length+' SKU(s): '+g.rows.map(r=>r.name+' / '+r.unit).join('; '),a);link(a,'Find more photos on Wikimedia Commons','https://commons.wikimedia.org/w/index.php?search='+encodeURIComponent(g.query)+'&title=Special:MediaSearch&type=image');if(!g.generic)elem('p','Brand/pack must match exactly; otherwise leave unselected.',a);let s=elem('section','',a);if(!g.candidates.length)elem('p','No candidate collected. Obtain a supplier photograph or run Find-Photos.cmd.',s);let clear=elem('button','Clear selection',a);clear.onclick=()=>{selected.delete(g.key);render();update();};for(const [i,c] of g.candidates.entries()){let b=elem('div','',s);b.className='candidate';let im=elem('img','',b);im.loading='lazy';im.src=c.url;im.alt=c.title;elem('small',c.title,b);elem('small',c.credit+' / '+c.license,b);link(b,'Source / license',c.source);let l=elem('label','',b);let r=elem('input','',l);r.type='radio';r.name=g.key;r.checked=selected.get(g.key)===i;r.onchange=()=>{selected.set(g.key,i);update();};l.append(document.createTextNode(g.generic?'Approve as reference photo':'Approve only if exact brand and pack'));}}}
const q=s=>"'"+String(s??'').replaceAll("'","''")+"'";
document.getElementById('export').onclick=()=>{let rows=[];for(const g of groups){if(!selected.has(g.key))continue;const c=g.candidates[selected.get(g.key)];if(!c)continue;for(const p of g.rows){let m={image_url:c.url,image_source:c.source,image_credit:c.credit+' / Wikimedia Commons; '+c.license+'; '+c.license_url,image_license:c.license,image_note:g.generic?'Owner-approved reference photo; retail pack may differ.':'Owner reviewed brand and pack against product photo.',reference_photo:g.generic};rows.push('('+[q(p.sku),p.sku?'NULL':String(Number(p.id)),q(p.name),q(p.unit),q(p.brand),q(JSON.stringify(m))+'::jsonb'].join(',')+')');}}if(!rows.length){alert('Select an approved photo first.');return;}let sql=`-- Manually approved product photos; review before running.\nBEGIN;\nSET LOCAL standard_conforming_strings=on;\nCREATE TEMP TABLE ss_photo_review(sku text,old_id bigint,name text,unit text,brand text,meta jsonb) ON COMMIT DROP;\nINSERT INTO ss_photo_review VALUES\n${rows.join(',\\n')};\nUPDATE store_private.catalog c SET data=c.data || p.meta FROM ss_photo_review p\nWHERE ((p.sku<>'' AND c.data->>'sku'=p.sku AND c.data->>'catalog_seed'='family-v1') OR (p.old_id IS NOT NULL AND c.id=p.old_id)) AND c.data->>'name'=p.name AND c.data->>'unit'=p.unit AND c.data->>'brand'=p.brand AND coalesce(btrim(c.data->>'image_url'),'')='';\nCOMMIT;\nSELECT count(*) AS total_products,count(*) FILTER(WHERE coalesce(btrim(data->>'image_url'),'')<>'') AS products_with_photo_url FROM store_private.catalog;`;let blob=new Blob([sql],{type:'text/plain;charset=utf-8'});let url=URL.createObjectURL(blob);let a=document.createElement('a');a.href=url;a.download='Approved-Photos.sql';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);};document.getElementById('filter').oninput=render;render();update();</script></html>'''


def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--offline',action='store_true',help='Only regenerate gallery from local cache.')
    ap.add_argument('--limit',type=int,default=0,help='Maximum new search groups this run; 0 means all.')
    args=ap.parse_args()
    items=groups(json.loads(CATALOG.read_text(encoding='utf-8'))['products'])
    cache=json.loads(CACHE.read_text(encoding='utf-8')) if CACHE.exists() else {}
    print(f'{sum(len(g["rows"]) for g in items)} missing SKUs across {len(items)} review groups.',flush=True)
    done=0
    if not args.offline:
        try:
            for g in items:
                if g['key'] in cache:continue
                if args.limit and done>=args.limit:break
                cache[g['key']]=lookup(g['query']);done+=1
                CACHE.write_text(json.dumps(cache,ensure_ascii=False),encoding='utf-8')
                print(f'{done}: {g["query"]} ({len(cache[g["key"]])} candidates)',flush=True)
                time.sleep(1.2)
        except (OSError,RuntimeError,KeyboardInterrupt) as e:
            print('Search stopped; existing cache retained:',e)
    GALLERY.write_text(generate_gallery(items,cache),encoding='utf-8')
    print(f'Review gallery: {GALLERY}\nNo database changes made. Candidate count is not verified photo coverage.')

if __name__=='__main__':main()
