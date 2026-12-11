> Historical guide for an earlier admin release. For Admin UI 3 / 2.3.1 and the current missing-helper repair, follow [Modern-Admin.md](../Modern-Admin.md). The older database diagnosis below is a dated snapshot.

# Smart Store — Dashboard graphs ও connection diagnosis

## কেন error হচ্ছিল

১১ ডিসেম্বর ২০২৬-এ connected project read-only পরীক্ষা করা হয়েছে। App configuration এবং connected Supabase project একই: `YOUR_PROJECT_REF` (Smart Store)। Project status ছিল `ACTIVE_HEALTHY`।

| পরীক্ষা | ফল |
| --- | --- |
| Existing customer snapshot / mutation functions | আছে |
| `public.store_admin_query(text,jsonb)` | পাওয়া যায়নি |
| `public.store_admin_mutate(text,jsonb)` | পাওয়া যায়নি |
| New admin metadata / purchase tables | পাওয়া যায়নি |
| Existing catalog | ১,১৩২টি product |
| Existing orders | ৮টি order; এর মধ্যে ২টি delivered |

অর্থাৎ Supabase connection সচল, কিন্তু আগের source update-এর **Admin.sql migration database-এ তখন ছিল না**। নতুন admin screen যে functions ব্যবহার করে সেগুলো না থাকায় data load হয়নি। পুরোনো login/customer data কাজ করা মানেই নতুন admin functions install হয়ে গেছে—এমন নয়।

**এই follow-up প্রস্তুত করার সময় live migration-এর অনুমতি চাওয়া হয়েছে; অনুমতি না পাওয়া পর্যন্ত database পরিবর্তন করা হয়নি।** Source ZIP-এর graph changes missing server functions নিজে install করে না।

## Graph ও layout পরিবর্তন

- **Sales trend:** নির্বাচিত সময়ের দৈনিক gross delivered sales দিয়ে line/area chart, BDT total, date axis এবং selected-day amount/order count। Chart tap বা Previous/Next day দিয়ে দিন দেখা যায়।
- **Order status:** নির্বাচিত সময়ের placed orders এখন কোন status-এ আছে তার horizontal count bars।
- **Top products:** Reports-এ delivered revenue অনুযায়ী সর্বোচ্চ ৫টি product-এর bar chart। Sales returns আলাদাভাবে দেখানো হয়।
- **Compact filters:** Today / 7 days / 30 days / Custom। Custom date dialog-এ সর্বোচ্চ ৩৬৬ দিনের range বেছে নেওয়া যায়।
- Summary cards আগে; chart তার পরে। Hundreds of daily rows main page-এ না রেখে View daily figures dialog-এ রাখা হয়েছে।
- Empty data, zero sales এবং failed request আলাদা state। কোনো sample sales বা কাল্পনিক graph যোগ করা হয়নি। পুরোনো delivery date জানা না থাকলে report-এর existing historical-date notice থাকে।
- কোনো chart library/dependency যোগ করা হয়নি; existing Java/Android Views ব্যবহার করা হয়েছে।

## Error handling পরিবর্তন

আগে সাধারণ HTTP 404-ও migration missing ধরে একই message দেখাত। এখন missing/stale RPC (`PGRST202`), incompatible schema, invalid API address, sign-in, role denial, network ও service failure আলাদাভাবে দেখায়।

Setup failure হলে clean card-এ **View setup steps**, **Retry after setup** এবং **Connection details** পাওয়া যাবে। Details-এ শুধু project host, RPC ও error code থাকে; API key/token থাকে না।

## বর্তমান error দূর করতে কী করতে হবে

1. Supabase-এ **Smart Store** project খুলে **SQL Editor → New query** নাও। সরাসরি: https://supabase.com/dashboard/project/YOUR_PROJECT_REF/sql/new
2. আগের দেওয়া **Admin.sql** পুরোটা paste করে Run করো। ZIP-এর `backend/database/010-admin-operations.sql` একই migration। এটি এই follow-up-এ বদলানো হয়নি। একটি copy run করলেই হবে।
3. Query সফল হয়েছে নিশ্চিত করে app-এ **Retry / Retry after setup** চাপো। Existing admin APK-ও এই migration-এর functions ব্যবহার করে; graph layout পেতে নতুন source থেকে APK build করবে।
4. Approved admin account ব্যবহার করো। Sign-in role পুরোনো থাকলে account access refresh অথবা sign out/sign in করো।

এই update-এর জন্য catalog/photo seed বা base schema আবার চালানোর প্রয়োজন নেই। Existing Supabase project-এ admin migration যোগ হবে।

### আগে SQL run করে থাকলে

এই read-only query দিয়ে functions আছে কি না দেখো:

```sql
select
  to_regprocedure('public.store_admin_query(text,jsonb)') as admin_query,
  to_regprocedure('public.store_admin_mutate(text,jsonb)') as admin_mutation;
```

কোনো result `NULL` হলে migration শেষ হয়নি বা অন্য project-এ চালানো হয়েছে—SQL Editor-এর error/result যাচাই করো।

**দুটি function আছে অথচ `PGRST202` থাকলেই** API schema cache refresh করতে পারো:

```sql
NOTIFY pgrst, 'reload schema';
```

তারপর Retry করো। Functions না থাকলে cache refresh সেগুলো তৈরি করবে না।

## এই follow-up-এ source files

| অবস্থা | File |
| --- | --- |
| New | `android/app/src/main/java/member1backend/AdminCharts.java` |
| Modified | `android/app/src/main/java/member1backend/AdminScreens.java` |
| Modified | `android/app/src/main/java/member1backend/AdminUi.java` |
| Modified | `android/app/src/main/java/member1backend/StoreRepository.java` |

README, এই guide এবং `docs/ADMIN-DASHBOARD-VALIDATION.json`-ও যোগ/আপডেট হয়েছে। আগের admin migration, inventory/purchase/order implementation এবং customer features এই graph follow-up-এ পরিবর্তন করা হয়নি।

## কী যাচাই করা হয়েছে

Changed/new Java syntax এবং chart/report API field/signature consistency check করা হয়েছে। Single-day, empty/zero data, unique dates, large amount, date range, stale load callbacks ও error classification source review করা হয়েছে। New Android dependency বা Gradle configuration পরিবর্তন নেই।

এটি APK compile বা physical-device test নয়। Gradle build, emulator, SDK download এবং full test suite চালানো হয়নি। আগের admin backend-এর isolated SQL validation আগের `docs/ADMIN-VALIDATION.json`-এ আছে; এই follow-up সেই SQL পরিবর্তন করেনি।

## নিজের APK build-এর পর পরীক্ষা

1. Admin migration-এর পরে Dashboard, Products, Orders ও Reports data load হয় কি না।
2. Today / 7 days / 30 days / Custom বদলালে chart ও summary একসঙ্গে update হয় কি না।
3. Sales chart tap/Previous/Next দিয়ে daily amount এবং View daily figures-এর একই দিনের value মিলিয়ে দেখো।
4. Delivered orders না থাকা period-এ zero/empty state এবং order-status/top-product chart যাচাই করো।
5. Slow/offline network, custom-date dialog, large system font, vertical scroll, CSV/PDF এবং customer shopping navigation দ্রুত পরীক্ষা করো।

Official error reference: https://supabase.com/docs/guides/api/rest/postgrest-error-codes
