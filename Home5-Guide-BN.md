# Smart Store — Home 5 · version 2.3.3 (27)

## এই update-এর উদ্দেশ্য

তোমার দেওয়া Shwapno screenshots-এর section-based product display থেকে layout ধারণা নেওয়া হয়েছে। Smart Store-এর নিজস্ব সাদা–সবুজ রং, আগের live banner এবং তিন-column product cards রাখা হয়েছে। কোনো Shwapno logo, product photo, price, sales badge বা campaign banner কপি করা হয়নি।

## কী বদলেছে

- **Eco Wallet notification bell-এর পাশে** compact icon/“Eco” button। Home-এর বড় wallet card সরেছে; Profile-এর wallet entry আছে। ছোট screen/বড় font-এ header button icon-only হতে পারে। Tap করলে existing real Eco Wallet screen খোলে; Home-এ বানানো balance বা zero দেখানো হয় না।
- **এক Home-এ একই পণ্য পুনরাবৃত্তি বন্ধ।** Buy again, Deals, personal suggestions, category shelves এবং Explore more একসঙ্গে product নির্বাচন করে। একই product ID বা একই base product-এর অন্য pack পরের section-এ আবার আসে না।
- **বিষয় অনুযায়ী section:** ফল–সবজি, মাছ–মাংস, রান্নার প্রয়োজন, ডেইরি/নাশতা, snacks/drinks, personal care এবং home cleaning। Store-এ matching products থাকলেই section দেখায়। Buy again কেবল delivered orders এবং personalized suggestions কেবল real purchase/favourite signals থেকে আসে।
- প্রতিটি Home shelf-এ সর্বোচ্চ তিনটি আলাদা পণ্য। যথেষ্ট আলাদা পণ্য না থাকলে এক/দুইটি থাকবে বা section লুকাবে; একই কলা/আপেল দিয়ে row ভরবে না।
- **See all** এখন সেই section-এর matching collection খোলে। Search, filter, pagination ও Clear filters-এ section scope বজায় থাকে। পুরো collection-এ আসল pack variants দেখা যায়—Home-এর repeat suppression catalog থেকে পণ্য delete করে না।
- Explore more-তেও ওপরের পণ্য পুনরায় আসে না। কোনো local filter-এ আর item না থাকলে full collection খোলার link আছে।
- আগের banner files, app theme, product photos, cart/checkout logic, admin module এবং database scripts এই update-এ পরিবর্তন করা হয়নি।

## SQL আবার চালাতে হবে?

**এই Home 5 update-এর জন্য নতুন SQL নেই।** আগের Home 4-এর Customer-Update.sql সফলভাবে চালানো থাকলে আবার চালানোর দরকার নেই। Wallet-এর আগের migration একবারও না চালিয়ে থাকলে সেটি এখনও প্রয়োজন—ZIP-এ আগের SQL অপরিবর্তিত আছে। Home layout বদলানোর জন্য নতুন database বা seed দরকার নেই।

Catalog-এর pending price/stock flags অক্ষত। Category shelves-এ আগে ready products আসে; প্রয়োজন হলে actual catalog-এর pending items-ও তাদের review label ও disabled Add-সহ দেখা যেতে পারে। Admin price/stock verify না করা পর্যন্ত সেগুলো কেনা যাবে না। এই update price/stock audit বা নতুন photography করেনি।

## Local build ও verification

1. ZIP extract করে `Smart-Store-App/android` Android Studio-তে খোলো।
2. নিজের local SDK/signing configuration দিয়ে build/install করো। Profile-এ **2.3.3** version দেখো।
3. Home-এ wallet notification bell-এর পাশে আছে এবং বড় wallet box নেই—দেখো।
4. Home scroll করে same product/pack family একাধিক section-এ আসছে কি না দেখো; প্রয়োজন হলে product names note করো।
5. প্রতিটি See all → matching collection; তারপর search/filter/clear/back কাজ করছে কি না দেখো।
6. Product Add, quantity, wishlist, checkout ও Eco Wallet opening আগের মতো কাজ করছে কি না পরীক্ষা করো।
7. No-history account-এ বানানো Buy again নেই; sparse/out-of-stock catalog-এ repeat দিয়ে section fill হয় না; বড় font-এ header/cards চাপা পড়ে না।

## পরিবর্তিত files

`android/app/src/main/java/`-এর নিচে:

- `member3catalog/HomeScreen.java` — header wallet placement, themed shelves ও non-repeated Explore more।
- `member3catalog/HomeMerchandising.java` — নতুন live collection selection ও shared product-family exclusions।
- `member3catalog/CatalogScreen.java` — collection routing, scoped search/reset/back।
- `member2account/EcoWalletScreen.java` — compact header entry; existing wallet flow unchanged।

এ ছাড়া `android/app/build.gradle`-এ version; README; এই guide ও focused validation report। কোনো Android dependency যোগ হয়নি।

## যাচাইয়ের সীমা

পরিবর্তিত Java syntax ও API/route compatibility পরীক্ষা করা হয়েছে। Selection helper-এর ২৪টি focused check actual helper code দিয়ে isolated fixtures-এ passed; বিস্তারিত `docs/HOME5-SELECTION-VALIDATION.json` এবং `docs/HOME5-STATIC-VALIDATION.json`-এ আছে। Fixture JSON adapters Android runtime নয়।

**Gradle build, APK/AAB, Android device/emulator rendering, full test suite বা live database change করা হয়নি।** তোমার Android Studio build এবং বাস্তব device test-ই final verification।
