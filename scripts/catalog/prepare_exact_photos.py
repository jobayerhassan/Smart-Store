"""Generate a data-only SQL patch from manually approved exact-SKU photos. No network or credentials."""
import argparse, csv, json
from pathlib import Path
from urllib.parse import urlparse


def quote(value):
    return "'" + str(value).replace("'", "''") + "'"


def https(value):
    p = urlparse(value)
    return p.scheme == 'https' and bool(p.hostname) and not p.username and not p.password


def generate(csv_path, catalog_path):
    catalog = json.loads(Path(catalog_path).read_text(encoding='utf-8'))['products']
    known = {(str(p['id']), p.get('sku','')): p for p in catalog}
    rows, seen = [], set()
    with open(csv_path, encoding='utf-8-sig', newline='') as f:
        for row in csv.DictReader(f):
            url = row.get('approved_exact_photo_url','').strip()
            if not url:
                continue
            identity = (row['id'], row['sku'])
            p = known.get(identity)
            if p is None or any(row[k] != p.get(k,'') for k in ('name','brand','unit')):
                raise ValueError(f'Unrecognized or mismatched identity {identity}')
            if identity in seen:
                raise ValueError(f'Duplicate approved product {identity}')
            seen.add(identity)
            source = row.get('approved_photo_source','').strip()
            credit = row.get('approved_photo_credit','').strip()
            license = row.get('approved_photo_license','').strip()
            if row.get('approved_exact_match','').strip().upper() != 'YES' or not https(url) or not https(source) or not credit or not license:
                raise ValueError(f'{identity}: require exact-match YES, HTTPS photo/source, credit and license/permission')
            meta = dict(image_url=url,image_source=source,image_credit=credit,image_license=license,
                        image_note='Supplier or owner approved exact product photo.',reference_photo=False)
            rows.append('('+','.join((quote(row['sku']), 'NULL' if row['sku'] else str(int(row['id'])),
                quote(row['name']),quote(row['unit']),quote(row['brand']),quote(json.dumps(meta,ensure_ascii=False))+'::jsonb'))+')')
    if not rows:
        raise ValueError('No approved exact photos. Complete the review fields first.')
    return '''-- Exact product photos approved by the catalog owner. Review before execution.
BEGIN;
CREATE TEMP TABLE ss_approved_photos(sku text,old_id bigint,name text,unit text,brand text,meta jsonb) ON COMMIT DROP;
INSERT INTO ss_approved_photos VALUES\n'''+',\n'.join(rows)+''';
UPDATE store_private.catalog c SET data=c.data || p.meta
FROM ss_approved_photos p
WHERE ((p.sku<>'' AND c.data->>'sku'=p.sku AND c.data->>'catalog_seed'='family-v1') OR (p.old_id IS NOT NULL AND c.id=p.old_id))
AND c.data->>'name'=p.name AND c.data->>'unit'=p.unit AND c.data->>'brand'=p.brand
AND (coalesce(btrim(c.data->>'image_url'),'')='' OR c.data->>'reference_photo'='true');
COMMIT;
SELECT count(*) AS total_products,
 count(*) FILTER(WHERE coalesce(btrim(data->>'image_url'),'')<>'') AS products_with_photo_url,
 count(*) FILTER(WHERE data->>'reference_photo'='true') AS reference_photos
FROM store_private.catalog;
'''

if __name__=='__main__':
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('review_csv');ap.add_argument('catalog_json');ap.add_argument('output_sql')
    a=ap.parse_args();Path(a.output_sql).write_text(generate(a.review_csv,a.catalog_json),encoding='utf-8')
    print('SQL generated; no database operation performed.')
