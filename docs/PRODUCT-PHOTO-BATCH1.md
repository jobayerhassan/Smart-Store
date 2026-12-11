# Smart Store: product photograph batch 1

This is a source-code and SQL update, not a deployed database update. No APK build has been performed.

## Coverage
- Catalog: 1,132 SKUs. Original catalog had 32 photo URLs.
- Batch 1 adds 58 SKU reference-photo links based on 27 Wikimedia Commons files. Total: 90 SKUs with reference photo URLs, 1,042 without a URL in this source catalog.
- These are real-source reference photos, NOT verified exact supplier/retail pack shots. The source page/author/license are recorded. Pack size, variety, packaging and supplier may differ. The photo files themselves could not be downloaded and end-to-end loading is unverified; internet access from the packaging environment was unavailable.
- Generic shampoo, hair oil, cream, etc. can have reference photos, but no claim that a generic SKU is a branded product. Existing branded Sunsilk and Vaseline pack images have not been verified. Vaseline searches currently find a generic petroleum jelly lotion, not a verified Vaseline-branded SKU.
- The product image view uses an honest unavailable state when no real-photo URL can be loaded, not category drawings posing as product photographs. Actual reference photos carry an in-image label and details screen credit/source link. Category artwork is unchanged.

## Install
1. Review and run `backend/database/008-product-photo-batch1.sql` in your existing Supabase SQL Editor. This includes earlier 32 reference URLs for convenience; it fills blank photo URLs only and does not change prices, stock, IDs, data outside photo fields, security policies or schema. Do NOT re-run the 1,078 product seed.
2. Check the verification SELECT in the SQL result. 90 photo URLs is the expected number if the original catalog matches and no extra photos were added previously. Existing images are preserved.
3. Build the Android APK locally and refresh the app. Search `sampo`, `saban`, `heair oil`, `fashwash`, `vajline`, `tometo sos`, `chips`, `cream` and `egg`. Check photos on Home, Categories, search, detail and cart. Existing APKs can load database photo links, but new alias logic and reference badge require the updated APK.
4. If a specific thumbnail fails to load, check its source/license and replace it with an owner-approved hosted image. Do not disable network security or authorization to fix image access.

## Completing the remaining exact photographs
`PRODUCT-PHOTO-REVIEW.csv` inventories all 1,132 SKUs. Fill `approved_exact_photo_url`, `approved_photo_source`, `approved_photo_credit`, `approved_photo_license`, and `approved_exact_match=YES` only for an exact product/brand/pack photo you have permission to use. Use your supplier or own store photography, ideally white background with consistent framing and stable HTTPS hosting. The existing admin image URL field also accepts individual approved URLs.

From the project root, use Python 3:
```
python scripts/catalog/prepare_exact_photos.py docs/PRODUCT-PHOTO-REVIEW.csv android/app/src/main/assets/catalog.json approved-photos.sql
```
Review the output SQL before running it. The script validates identity and review fields, and produces a guarded update that only replaces blank or reference images. It does not fetch images, verify licensing claims, upload storage objects or connect to a live database. Keep your own photo rights/permissions evidence.

## Verification
- Java ProductSearch compiled with local JDK; previous 18 smoke checks and 32 new alias checks passed against 1,132 catalog entries (see scripts/catalog results).
- SQL data-only mapping identity and preservation checked against the local catalog; production SQL execution not performed. APK build, live image loading and live Supabase tests are pending.
