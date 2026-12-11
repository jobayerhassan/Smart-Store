# Smart Store — Customer Home 4 · 2.3.2 (26)

## এই update-এ কী আছে

সাদা `#FFFFFF` background ও একই green accent রেখে Home, shared product cards, product detail এবং Eco Wallet-এর source update করা হয়েছে। আগের Supabase banner image, তার লেখা এবং carousel content রাখা হয়েছে; image পুরোটা দেখাতে fit পরিবর্তন হয়েছে। Canva-তে reference ও banner upload করা গেলেও design creation tool team admin বন্ধ রেখেছেন, তাই এই deliverable-এ editable Canva design নেই।

- স্বাভাবিক phone width/font-এ প্রতি row-তে **তিনটি সম্পূর্ণ product card**। পাশে কাটা third card বা বড় horizontal two-card rail নেই। খুব সরু window বা বড় accessibility font-এ দুই/এক column হয়, যাতে লেখা ও controls চাপা না পড়ে।
- ছবির আকার, spacing, দুই লাইনের নাম, pack, price ও Add control compact করা হয়েছে। Cart-এ থাকা পণ্যের quantity আলাদা sheet-এ স্পষ্ট `− / +`, Remove ও Update cart দিয়ে বদলায়।
- আগের banner-এর নিচের shortcut area-তে Offers, Pantry, Freshness, Orders এবং Brands; তার পরেই দৃশ্যমান Eco Wallet।
- Smart refill আসল delivered purchases এবং recorded pantry/cart দেখে review list দেখায়। Customer বেছে দিলে এক pack করে যোগ হয়। বানানো milk/eggs suggestion নেই।
- `Live budget ৳1,500`-এর বদলে actual cart subtotal। Budget planning এখনও Planner-এ আছে; Home-এ কোনো বানানো budget দেখায় না।
- Shop by category-তে তিন column; Recipes, Family essentials ও Saved lists সরাসরি সঠিক planner tool খোলে।
- Buy again কেবল delivered order থেকে। ব্যক্তিগত history না থাকলে “Explore products” লেখা হয়। Categories-এর reorder আর এলোমেলো পণ্য স্বয়ংক্রিয়ভাবে যোগ করে না।
- Profile-এ fake points/ring/progress সরিয়ে Eco Wallet ও real active-order status দেখানো হয়েছে। Login menu থেকে Explore preview entry সরানো হয়েছে। পুরোনো internal preview classes architecture অক্ষত রাখতে আছে; signed-in customer data live Supabase থেকে আসে।
- Product detail-এ uncounted rating/seeded sold count দেখানো হয় না। Stock/price pending হলে তা স্পষ্ট লেখা থাকে।
- মূল login, cart, checkout, address, wishlist, admin tabs এবং planner algorithms রাখা হয়েছে। Planner-এ direct Home entry, pending-catalog filtering ও safe retry-র ছোট integration fix আছে।

## প্রয়োজনীয় SQL — তোমার existing Supabase project

এই archive-এর মূল folder-এ **Customer-Update.sql** আছে; আলাদা download-ও দেওয়া হয়েছে। এতে একই transaction-এ তিনটি update:

1. আগে তৈরি admin RPC-র missing private helper repair (Admin-Repair.sql)।
2. Eco Wallet-এর private container/ledger/request tables এবং authenticated RPC।
3. নতুন order তৈরির সময় pending price/stock ও invalid catalog যাচাই।

**আগের Smart Store base schema এবং Admin.sql / 010-admin-operations.sql install থাকতে হবে।** Helper repair নিজে admin dashboard/product-management module install করে না। তোমার existing project-এ admin module আগে install থাকলে শুধু Customer-Update.sql চালাবে। যদি `store_admin_query`/`store_admin_mutate` একেবারেই না থাকে, আগে এই ZIP-এর Admin.sql লাগবে।

### কীভাবে চালাবে

1. Supabase Dashboard-এ app-এর একই **Smart Store** project খোলো।
2. **SQL Editor → New query**।
3. `Customer-Update.sql` VS Code/Notepad-এ খুলে **পুরো text** copy করে editor-এ paste করো।
4. পুরো query **Run** করো। Error হলে exact message রেখে দাও; পুরো update এক transaction, তাই মাঝপথের success ধরে নিও না।
5. Success-এর পরে updated app-এ sign out/sign in অথবা সংশ্লিষ্ট page Refresh করো।

SQL product seed, পুরোনো order, account role বা existing checkout RPC বদলায় না; fake balance বা product row তৈরি করে না। পুনরায় চালানোর compatibility isolated PostgreSQL-এ পরীক্ষা করা হয়েছে। নতুন database বানাতে বা catalog seed আবার চালাতে হবে না। এই কাজের সময় live database পরিবর্তন করা হয়নি।

## পণ্যের “Awaiting review” কেন দেখাবে

Catalog-এ `sample_price` বা `sample_stock` থাকলে সেটি এখনও store যাচাই করেনি। এই update শুধু label মুছে সেই সংখ্যাকে আসল stock/price হিসেবে দেখায় না।

Admin → **Products → product Edit**-এ actual selling price, pack ও quantity যাচাই/সংশোধন করে বিদ্যমান price/stock verification controls দিয়ে confirm করো। তারপর Save এবং customer catalog Refresh করো। যাচাই না হওয়া পণ্য browse/detail-এ দেখা যাবে, কিন্তু কেনা যাবে না; recommendations/refill/planner matching-এও বাদ যাবে। Existing cart-এ থাকলে Remove করা যাবে।

Reference photo থাকলে “Reference photo” লেখা থাকবে। এই update নতুন official product photography, merchant price research বা inventory audit করেছে—এমন দাবি করে না।

## Eco Wallet-এর বাস্তব flow

1. Delivered order-এর বিপরীতে admin **Manage → Eco containers & returns → Record issued container** খোলে। Container label, সত্যি নেওয়া refundable deposit ও receipt/reference লেখে।
2. Customer **Home/Profile → Eco Wallet**-এ সেই container দেখতে পায় এবং **Request a return** করতে পারে। Request করলেই টাকা যোগ হয় না।
3. Admin physical container গ্রহণ করে **Verify received container** confirm করলে recorded deposit একবার credit হয়।
4. টাকা বাস্তবে ফেরত দেওয়ার পরে admin amount, method এবং unique payment reference দিয়ে payout record করে। Customer transaction history-তে credit/payout ও balance দেখে।

এটি actual deposit/return accounting। এটি bKash/Nagad payment gateway নয়, এবং wallet credit নিজে থেকে checkout bill থেকে কাটে না। কোনো container record না থাকলে server-এর সত্যিকারের zero/empty state দেখায়; connection failure-কে zero হিসেবে দেখায় না।

## Android Studio-তে তোমার কাজ

- ZIP extract করে `Smart-Store-App/android` folder Android Studio-তে খোলো।
- নিজের existing local SDK/signing configuration ব্যবহার করো। Supabase public project configuration বদলানোর দরকার নেই যদি একই store ব্যবহার করো।
- নিজে build/install করো। Profile-এ version **2.3.2** দেখাবে; admin Manage-এ existing Admin UI 3 design-এর version-ও 2.3.2 হবে।
- পুরোনো APK একই নামে চালিয়ে new source পরীক্ষা করো না; version দেখে নিশ্চিত হও।

## ছোট test checklist

- Home: original banner পুরো দেখা যায়; Eco Wallet সহজে দেখা যায়; normal font-এ cards তিনটি করে থাকে; scroll/navigation overlap নেই।
- Small/large font: product name/price পড়া যায়; Add এবং quantity sheet চাপা যায়; প্রয়োজনে grid কম column নেয়।
- Search/Brands/Categories/Offers: actual filtered catalog; product tap → correct detail; wishlist save/reopen works।
- Verified product: Add → cart; quantity change/remove; stock limit; checkout total ও order confirmation। Pending product: purchase বন্ধ, remove allowed।
- Buy again: no-history account-এ fake purchases নেই; delivered order-এর available products দেখায়; Categories reorder আগে review খোলে।
- Smart refill/Planner: নির্বাচন করে Add; stock/pack বদলালে review; response interruption হলে Cart দেখে একই selection retry, duplicate quantity নয়।
- Eco: customer record নেই → true empty state; delivered order + received deposit → issue; request → admin verify → one credit; recorded payout → correct remaining balance। অন্য customer-এর ledger দেখা যায় না।
- Admin Dashboard/Reports: SQL success-এর পর refresh; recorded date range-এ actual chart/data বা honest empty state। Logout এবং customer/admin role routing পরীক্ষা করো।

## পরিবর্তিত ও নতুন files

Java sources সবই `android/app/src/main/java/`-এর নিচে:

| Package | Files |
| --- | --- |
| member1backend | AccountScreens.java, AdminManageScreen.java, StoreRepository.java |
| member2account | EcoWalletScreen.java, **EcoWalletRepository.java (new)**, LoginScreen.java |
| member3catalog | HomeScreen.java, **HomeContent.java (new)**, ProductCards.java, **CompactProductGrid.java (new)**, HomeBannerCarousel.java, CatalogScreen.java, CategoriesScreen.java |
| member4shopping | PlannerScreen.java |
| member5core | StoreActivity.java (product detail), StoreImage.java (banner fit) |

আরও: `android/app/build.gradle` version bump; root `Customer-Update.sql`, `Eco-Wallet.sql`, `Catalog-Readiness.sql`; numbered migrations `012-eco-wallet.sql`, `013-catalog-readiness.sql`; README ও এই guide; docs-এ static/SQL validation reports। নতুন Android dependency যোগ হয়নি।

## কী যাচাই হয়েছে, কী হয়নি

পরিবর্তিত Java-র syntax parsing, XML well-formedness, নতুন method/import/route/RPC compatibility review করা হয়েছে। Planner-এর existing Java17 record syntax parser সমর্থন করে না; নতুন/পরিবর্তিত methods আলাদাভাবে parse এবং বাকি file baseline-এর সঙ্গে compare করা হয়েছে।

Eco SQL-এর 28টি, order-readiness-এর 23টি এবং exact combined SQL-এর 8টি focused isolated PostgreSQL check passed। এর মধ্যে privacy/role access, duplicate retry, ledger balance, existing-data preservation, last-unit checkout ও failed-order rollback আছে। বিস্তারিত `docs/*VALIDATION.json`-এ।

**Gradle build, APK/AAB, emulator/device rendering, full test suite, live migration, actual payment transfer বা authenticated live end-to-end flow চালানো হয়নি।** Source প্রস্তুত; local build ও বাস্তব device/database verification তোমার করতে হবে। নতুন SQL ছাড়া Eco Wallet চলবে না; pending catalog data admin যাচাই ছাড়া order হবে না।
