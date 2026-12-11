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

## Database scripts

See the [database guide](backend/database/README.md) for setup. The admin module is in `backend/database/010-admin-operations.sql`. The compatibility script is in `backend/database/011-admin-compatibility.sql`.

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
