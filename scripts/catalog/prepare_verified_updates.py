#!/usr/bin/env python3
"""Build a reviewable, data-only SQL patch from explicitly confirmed CSV fields.
Never contacts a database. Run from your local computer; review resulting SQL before use.
"""
import csv, sys
from decimal import Decimal, InvalidOperation
from pathlib import Path
from urllib.parse import urlparse

def quote(s):
    if '\x00' in str(s): raise ValueError('Invalid NUL in value')
    return "'" + str(s).replace("'", "''") + "'"

def money(s):
    v=Decimal(s.strip())
    if not v.is_finite() or v<=0 or v>Decimal('10000000') or v!=v.quantize(Decimal('.01')):
        raise ValueError('Price must be positive with at most 2 decimal places')
    return format(v,'f')

def make(source, destination):
    commands=['-- Operator-confirmed catalog changes. Review and back up before execution.',
              '-- Blank confirmed fields are ignored. Existing IDs and stock are preserved.', 'BEGIN;']
    seen=set();n=0
    with open(source, encoding='utf-8-sig',newline='') as f:
        for row in csv.DictReader(f):
            price=row['confirmed_price_bdt'].strip();image=row['confirmed_image_url'].strip()
            if not price and not image:continue
            sku=row['sku'].strip();id_text=row['id'].strip()
            if sku: ident='data->>\'sku\'='+quote(sku)
            elif id_text.isdigit() and int(id_text)>0:ident='id='+str(int(id_text))
            else:raise ValueError('Missing SKU or original ID')
            if ident in seen:raise ValueError('Duplicate confirmed identity')
            seen.add(ident)
            guard=ident+' AND data->>\'name\'='+quote(row['product'])+' AND data->>\'unit\'='+quote(row['pack'])
            if price:
                value=money(price);old=money(row['old_demo_price_bdt']);proposed=money(row['proposed_demo_price_bdt'])
                # Guard against silently overwriting a price edited since the review export, and preserve valid offers.
                commands.append(f"UPDATE store_private.catalog SET price={value}, data=(data - 'price_reference_note' - 'price_reference_url') || jsonb_build_object('sample_price',false,'price_reviewed',true) WHERE {guard} AND price IN ({old},{proposed}) AND CASE WHEN coalesce(data->>'old_price','') ~ '^[0-9]+([.][0-9]+)?$' THEN (data->>'old_price')::numeric=0 OR (data->>'old_price')::numeric>={value} ELSE coalesce(data->>'old_price','')='' END;")
            if image:
                u=urlparse(image)
                if u.scheme!='https' or not u.hostname or u.username or u.password or len(image)>2000:
                    raise ValueError('Confirmed photo must use an approved HTTPS image URL')
                # Operator must own or have permission to use the submitted photo. Preserve unrelated existing uploads.
                original=row.get('reference_photo_url','').strip()
                commands.append(f"UPDATE store_private.catalog SET data=(data - 'image_credit' - 'image_source' - 'reference_photo') || jsonb_build_object('image_url',{quote(image)},'photo_reviewed',true) WHERE {guard} AND (coalesce(data->>'image_url','')='' OR data->>'image_url'={quote(original)});")
            n+=1
    if not n:raise ValueError('No confirmed_price_bdt or confirmed_image_url values entered')
    commands+=['COMMIT;','-- Verify the expected SKU updates using read-only SELECT queries.']
    Path(destination).write_text('\n'.join(commands)+'\n',encoding='utf-8')
    print(f'Prepared {n} confirmed product row(s). No SQL was executed.')
if __name__=='__main__':
    if len(sys.argv)!=3:raise SystemExit('Usage: python prepare_verified_updates.py REVIEW.csv OUTPUT.sql')
    try:make(sys.argv[1],sys.argv[2])
    except (ValueError,InvalidOperation,KeyError) as e:raise SystemExit(str(e))
