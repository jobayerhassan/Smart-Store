# Smart Store — Modern Admin UI 3

**Source release:** 2.3.1 · versionCode 25
**Prepared:** 11 December 2026 · Bangladesh time
**Baseline:** SmartStore-Admin2 source archive

## কী পরিবর্তন করা হয়েছে

সাদা `#FFFFFF` background ও সবুজ `#246347` brand রেখে পাঁচটি admin page নতুন করে সাজানো হয়েছে। তোমার desktop reference-এর card, graph ও information hierarchy ফোনের পাঁচটি bottom tab-এর সঙ্গে মানানো হয়েছে। আলাদা chart library বা Android dependency যোগ করা হয়নি।

| Page | নতুন উপস্থাপনা |
| --- | --- |
| Dashboard | Compact Today / 7 days / 30 days / Custom selector; চারটি KPI card; দিনের sales bar chart; order-status donut; inventory summary; best sellers; stock attention; product/order shortcuts |
| Products | Compact search ও filter button; All / Low stock / Out of stock / Hidden chips; আসল catalog photo, pack, price, stock badge ও private buying cost; Edit / Stock / History actions; pagination |
| Orders | Search; status chips; আলাদা date-filter dialog; order cards-এ customer, total, received, due/refund due; detail-এ status progress ও বর্তমান অনুমোদিত action |
| Reports | Delivered sales, returns, received payments, cash refunds; daily chart; profit/expenses/supplier dues; purchase/stock summaries; daily figures ও CSV export |
| Manage | Admin profile ও app version; Store operations / Catalog & customers / History & settings groups; signed-in connection check; দৃশ্যমান Logout |

পাঁচটি মূল page-এর header-এ Logout আছে। Manage-এর নিচেও সরাসরি Logout আছে। Confirmation-এর পর বিদ্যমান sign-out flow চলে, token/session ও admin navigation history পরিষ্কার করে login page দেখায়। Network logout request ব্যর্থ হলেও বিদ্যমান repository স্থানীয় session মুছে দেয়।

## Supabase সমস্যা — বর্তমান নির্ণয়

Read-only check-এ app-এর configured project এবং connected Smart Store project একই পাওয়া গেছে: `YOUR_PROJECT_REF`। Project status ছিল `ACTIVE_HEALTHY`। `store_admin_query(text,jsonb)` এবং `store_admin_mutate(text,jsonb)` এখন database-এ আছে। আগের guide-এ RPC missing বলা হয়েছিল; সেটি আগের পরীক্ষার অবস্থা, বর্তমান অবস্থা নয়।

বর্তমান পরীক্ষায় তিনটি private dependency পাওয়া যায়নি:

- `store_private.valid_iso_date(text)`
- `store_private.normal_phone(text)`
- `store_private.ensure_account(uuid)`

Recent PostgreSQL logs-এ error `42883` পাওয়া গেছে: `store_private.admin_date` থেকে `store_private.valid_iso_date(value)` call ব্যর্থ হচ্ছে; call chain-এ `public.store_admin_query` আছে। তাই এটি অসম্পূর্ণ database deployment-এর নির্দিষ্ট সমস্যা। একই error দেখলেই internet/Supabase connection নেই বলে ধরা ঠিক হবে না।

Source-এ setup, schema mismatch, wrong route, expired sign-in, denied access ও network error আলাদা করা আছে। নতুন Connection details-এ app edition/version, project host, endpoint ও error code দেখা যাবে; token/API key দেখানো হয় না। Manage-এর Check connection ব্যবহারকারীর নিজস্ব signed-in session দিয়েই admin query চালায়; success না পেলে connected লেখা দেখায় না।

### এই existing store-এর জন্য repair

1. Supabase-এ **একই Smart Store project** খোলো, তারপর SQL Editor → New query।
2. এই archive-এর **`Admin-Repair.sql`** সম্পূর্ণ copy করে review করো। এই ছোট file-টিই existing installation-এর repair; পুরো base schema/catalog seed পুনরায় চালানোর প্রয়োজন নেই।
3. Run করে সফল result নিশ্চিত করো। কোনো SQL error হলে সেখানেই থামো এবং error text রাখো।
4. নতুন app খুলে Dashboard-এ Refresh অথবা Manage → Check connection চাপো। প্রয়োজন হলে account refresh/sign-in করো।

Repair file-টি transaction-এর মধ্যে শুধু অনুপস্থিত তিনটি private helper তৈরি করে, প্রয়োজনীয় account-column type যাচাই করে, helper-এর direct client execution বন্ধ রাখে এবং API schema reload notification দেয়। Existing helper body, public RPC body, product, order ও account/role data বদলায় না। আবার চালালে থাকা helper নতুন করে replace করে না।

`Admin-Repair.sql` এবং `backend/database/011-admin-compatibility.sql` একই SQL। Fresh admin installation-এর জন্য `Admin.sql` / `backend/database/010-admin-operations.sql`-এও এই compatibility অংশ যুক্ত আছে। **এই package প্রস্তুতের সময় live database-এ কোনো migration প্রয়োগ করা হয়নি।** Database change-এর জন্য তোমার অনুমোদন প্রয়োজন—এটি তোমার দেওয়া code-only শর্ত।

## APK build ও সঠিক version চেনা

1. ZIP-টি নতুন একটি folder-এ extract করো। Android Studio থেকে **এই extract করা project-এর `android` folder** খোলো।
2. তোমার local Android Studio দিয়ে build ও install করো। এই পর্যায়ে Gradle, APK/AAB build বা emulator চালানো হয়নি।
3. Admin account দিয়ে ঢুকে Manage খোলো। Profile card-এ **`Admin UI 3 · 2.3.1`** থাকতে হবে। এটি না থাকলে install করা app এই source version-এর নয়; সঠিক project/output APK বেছে আবার install করো।
4. নতুন পাঁচটি page-এ header Logout এবং bottom tab-এর matching line icons দেখো। Dashboard-এ পুরোনো বড় From / To / Apply dates form থাকবে না; Custom বেছে date dialog খোলা যাবে।

Existing application ID ও Supabase configuration রাখা হয়েছে। Gradle-এ শুধু versionCode/versionName বদলেছে; dependency বা signing configuration বদলায়নি। নতুন API key, নতুন database, chart package বা Android component configure করতে হবে না। আগের project-এর নিজস্ব signing setup তোমার স্থানীয় build-এ আগের নিয়মে ব্যবহার করো।

## পরিবর্তিত source files

### নতুন Java files

- `android/app/src/main/java/member1backend/AdminDesign.java` — common header, Logout, cards, badges, native line icons।
- `android/app/src/main/java/member1backend/AdminManageScreen.java` — grouped Manage page ও real-session connection check।

### পরিবর্তিত Java/config files

- `android/app/src/main/java/member1backend/AdminScreens.java` — Dashboard ও Reports composition; Manage routing।
- `android/app/src/main/java/member1backend/AdminCharts.java` — sales bars, order donut, real best-seller thumbnails/fallback।
- `android/app/src/main/java/member1backend/AdminInventoryScreens.java` — Products presentation/search/filter controls।
- `android/app/src/main/java/member1backend/AdminOrderScreens.java` — Orders presentation/search/filter controls।
- `android/app/src/main/java/member1backend/AdminUi.java` — matching repair guidance ও version diagnostics।
- `android/app/src/main/java/member5core/StoreActivity.java` — admin navigation icons ও accessible labels।
- `android/app/build.gradle` — version 2.3.1 / code 25।

### SQL ও documentation

- নতুন `Admin-Repair.sql` ও `backend/database/011-admin-compatibility.sql`।
- `Admin.sql` ও `backend/database/010-admin-operations.sql`-এ missing-helper bootstrap।
- এই `Modern-Admin.md`, `README.md`, `docs/ADMIN-MODERN-VALIDATION.json` এবং SQL repair validation record।
- পুরোনো `docs/ADMIN-DASHBOARD-FIX-BN.md` ও `docs/ADMIN-GUIDE-BN.md`-এর শুরুতে বর্তমান guide-এর link, যাতে আগের diagnosis নিয়ে বিভ্রান্তি না হয়।

## যাচাই ও সীমাবদ্ধতা

৮টি changed Java file-এর syntax, ৭৫টি shared method call, admin routing, ২৮টি XML resource এবং dependency/config differences হালকা static check দিয়ে যাচাই করা হয়েছে। Order payment/refund/status mutation methods ও product edit/stock/category mutation methods আগের source-এর সঙ্গে অপরিবর্তিত রাখা হয়েছে। Repair SQL-এর syntax ও missing-helper scenario স্থানীয় isolated PGlite runtime-এ ১৩টি focused check পাস করেছে; validation record archive-এ আছে। এগুলো Android compilation বা device test-এর বিকল্প নয়।

কোনো Gradle build, APK/AAB, emulator, পূর্ণ test suite, live data mutation বা GitHub push করা হয়নি। Phone layout, font scaling, chart gestures, CSV share, authenticated live RPC এবং APK build success তোমার local verification বাকি।

Graph ও KPI শুধু server-এর data দেখায়; demo revenue, invented growth percentage বা fake connected status নেই। নির্বাচিত সময়ে delivered sale না থাকলে empty/zero state দেখাবে। Historical buying cost অনুপস্থিত হলে gross profit/after-expense result “Not available” হতে পারে—সেখানে লাভ বানিয়ে দেখানো হয় না। Order status-এর percentage actual count থেকে হিসাব করা হয়; decimal rounding-এর কারণে মোট displayed percentage সামান্য এদিক-ওদিক হতে পারে।

## ছোট test checklist

- Admin login → Manage-এ `Admin UI 3 · 2.3.1`; customer login-এ customer interface।
- Repair সম্পন্ন হলে Manage → Check connection; Dashboard/Reports data load।
- Today / 7 days / 30 days / Custom; sales bar tap ও previous/next day; empty range।
- Products search, stock/category filters, pagination; একটি product edit ও stock adjustment।
- Orders search/status/date filter; detail, permitted status change, payment/refund confirmation।
- Reports-এর totals existing orders-এর সঙ্গে মেলানো; Daily figures ও CSV share।
- Manage-এর supplier/purchase/expense/history/settings links।
- Header Logout → confirm → login; Back চাপলে admin page ফেরত আসে কি না। Offline logout-ও check করো।
- ছোট screen ও বড় font-এ labels/buttons; page-এর শেষ content bottom tabs-এর আড়ালে আটকে যায় কি না।

এই phase এখানেই শেষ; customer/planner/catalog-এর পরের phase শুরু করা হয়নি।
