> এখানে `admin@example.com` ও `YOUR_PROJECT_REF` নমুনা হিসেবে দেওয়া হয়েছে। নিজের স্টোরের অনুমোদিত ইমেইল ও Supabase project reference ব্যবহার করুন।

# Smart Store 2.1.0 — তোমার নিজের ডেটাবেস, Google Login ও AI চালু করার নিয়ম

এই APK-তে নতুন ডিজাইন ও অনলাইন সংযোগের কোড আছে। **তোমার Supabase-এ নিচের সেটআপ এখনো করা হয়নি।** তোমার কোনো পাসওয়ার্ড বা গোপন key আমাদের দিতে হবে না।

## ১. আগে অ্যাপটি দেখো

`Smart-Store-Android.apk` ফোনে পাঠিয়ে Files থেকে ইনস্টল করো। আগের অ্যাপ থাকলে তার ওপর Update করবে; আগে uninstall করার প্রয়োজন নেই। উপরের **⋮ → Explore preview** চাপলে নমুনা পণ্য, ক্যাটাগরি, কার্ট, প্রোফাইল ও প্ল্যানার দেখা যাবে। প্রিভিউতে আসল অর্ডার বা অ্যাডমিন লগইন নেই।

পুরোনো সংস্করণের ফোনে রাখা SQLite ফাইল মুছে ফেলা হয় না। কিন্তু পুরোনো লোকাল অ্যাকাউন্ট/অর্ডার নতুন অনলাইন অ্যাকাউন্টে নিজে থেকে স্থানান্তরিত হয় না। অনলাইনে নতুন অ্যাকাউন্ট তৈরি করতে হবে।

## ২. Supabase-এ টেবিল ও নিয়ম তৈরি

তোমার Smart Store project খুলে **SQL Editor → New query**:

1. `backend/database/001-schema.sql` ফাইলের সম্পূর্ণ লেখা বসিয়ে **Run** করো।
2. নতুন query-তে `backend/database/002-catalog.sql` বসিয়ে **Run** করো। এতে ১১টি মূল ক্যাটাগরি ও ৫৪টি নমুনা পণ্য থাকবে।
3. `backend/database/004-admin-allowlist.sql` Run করো; এতে pre-approved Admin email যোগ হবে।
4. চাইলে একবারে `backend/database/000-DEPLOY-ALL.sql` Run করলেও এই তিন ধাপ একসঙ্গে হবে।
5. কোনো error হলে থামো এবং error message দেখো। একসঙ্গে বারবার এলোমেলো SQL চালানোর প্রয়োজন নেই।

স্ক্রিপ্ট private টেবিল, অনুমতি, প্রোফাইল, ঠিকানা, পণ্য, কার্ট, অর্ডার, ব্যানার ও public product-images storage তৈরি করে। `store_private` schema-কে Data API-এর exposed schemas-এ যোগ করবে না।

নমুনা পণ্যের দাম ও স্টক উদাহরণ। আসল অর্ডার নেওয়ার আগে নিজের তথ্য বসাবে। Admin → product → upload photo দিয়ে নিজের পণ্যের ছবি দিতে পারবে।

## ৩. Email login, verification ও password reset

**Authentication → Email templates**-এ:

- Confirm signup: `backend/email-confirmation.html` বসাও।
- Reset password: `backend/email-recovery.html` বসাও।

এগুলো ইমেইলে একটি code পাঠায়। ইউজার অ্যাপে অ্যাকাউন্ট তৈরির পরের verification ধাপ বা **Forgot password** দিয়ে code ব্যবহার করবে। নিজের ওয়েবসাইটের প্রয়োজন হয় না। ইমেইল পরিবর্তনের জন্য Supabase-এর ডিফল্ট email-change confirmation flow থাকে।

**বাস্তব ইউজারের ইমেইল পাঠাতে custom SMTP সেট করতে হবে।** Supabase-এর default mail service পরীক্ষার জন্য সীমিত: সাধারণত project team-এর অনুমোদিত ইমেইলেই পাঠায় এবং ঘণ্টায় ২টি মেইলের সীমা আছে। SMTP provider-এর নিজের free/paid সীমা আলাদা। সাধারণ ইউজারের signup চালুর আগে SMTP এবং confirmation/reset—দুটো ফোনে পরীক্ষা করো।

Supabase-এ password policy অন্তত ৮ অক্ষর রাখো। Email confirmation চালু রাখাই নির্ধারিত সেটআপ।

## ৪. APK-তে নিজের Project URL ও Publishable key বসাও

প্রথম পরীক্ষার জন্য অ্যাপের login page → **⋮ → Store setup**:

- Project URL: Supabase project home থেকে কপি।
- Publishable key: `sb_publishable_...` দিয়ে শুরু।
- Save → নিজের অ্যাকাউন্ট তৈরি ও verify → sign in।

**কাস্টমারদের দেওয়ার APK-তে এগুলো আগেই বসানো থাকবে।** এজন্য কম্পিউটারে:

1. `android/store-config.example.properties` কপি করে একই folder-এ `store-config.properties` নাম দাও।
2. নিজের URL ও Publishable key বসাও। `Secret key`, `service_role` বা Gemini key এখানে বসাবে না।
3. Android Studio-তে `android` folder খোলো, JDK 17 নির্বাচন করো। Gradle sync শেষে release build তৈরি করো। এই workspace-এ `Build-Android.cmd`-ও ব্যবহার করা যায়।
4. নতুন APK: `android/app/build/outputs/apk/release/app-release.apk`। ফাইলটির নাম `Smart-Store-Android.apk` দিয়ে বিতরণ করতে পারো।

Project URL/Publishable key client configuration; APK থেকে এগুলো পাওয়া সম্ভব। ডেটার নিরাপত্তা সার্ভারের অনুমতির নিয়মে, এগুলো লুকিয়ে রাখায় নয়।

## ৫. Admin account এবং Google Login

এই source-এ `backend/database/004-admin-allowlist.sql`-এ `admin@example.com` pre-approved `ADMIN` হিসেবে রাখা হয়েছে। `001-schema.sql` ও `002-catalog.sql`-এর পরে `004-admin-allowlist.sql` Run করো। Account আগে তৈরি না থাকলেও চলে; প্রথম successful login-এ backend authenticated email মিলিয়ে Supabase UUID link করবে। Password কোনো SQL table-এ রাখা হয় না।

Google Login-এর জন্য Google Cloud-এ Web OAuth Client বানিয়ে Authorized redirect URI হিসেবে `https://YOUR_PROJECT_REF.supabase.co/auth/v1/callback` দাও। Client ID/Secret Supabase → Authentication → Providers → Google-এ বসাও। Supabase → Authentication → URL Configuration → Additional Redirect URLs-এ `bd.edu.smartstore://login-callback` যোগ করো। Google Client Secret Android app-এ দেবে না।

Email/password অথবা Google—দুই login একই screen ব্যবহার করে। Backend role `ADMIN` হলে Admin Dashboard খুলবে; অন্য account default `CUSTOMER`। Customer নিজের role পরিবর্তন করতে পারে না এবং `admin.*` server mutation backend deny করে। `003-set-owner.sql` শুধু legacy fallback।

Admin থেকে পণ্য, স্টক, ছবি, অফার, ব্যানার, অর্ডারের status, দোকানের support email/phone সেট করতে পারবে।

## ৬. Gemini AI চালু

Supabase → **Edge Functions → Create / Deploy a function via editor**:

1. নাম দাও **smart-assistant**।
2. `backend/functions/smart-assistant/index.ts`-এর code বসাও।
3. Function settings-এ **Verify JWT with legacy secret** বন্ধ রাখো। Code নিজেই Supabase Auth দিয়ে প্রতিটি token যাচাই করে।
4. Edge Functions → **Secrets**-এ নিজে যোগ করো:

| নাম | মান |
| --- | --- |
| `GEMINI_API_KEY` | Google AI Studio থেকে তোমার গোপন key |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` |
| `STORE_PUBLISHABLE_KEY` | তোমার Supabase Publishable key |

`SUPABASE_URL` Supabase নিজে দেয়। Gemini key শুধু Secrets-এ থাকবে—অ্যাপ, ZIP, GitHub বা চ্যাটে নয়। Google AI Studio-তে Free tier রাখো; billing চালু করো না। মডেল/ফ্রি quota ভবিষ্যতে বদলাতে পারে।

২৯ সেপ্টেম্বর ২০২৬-এর [Google model availability](https://ai.google.dev/gemini-api/docs/deprecations) অনুযায়ী নতুন project-এর জন্য 2.5 সিরিজে প্রবেশ সীমিত; তাই নতুন Flash-Lite model রাখা হয়েছে। নিজের AI Studio-তে model availability এবং Free tier quota দেখে নিও।

Deploy শেষে signed-in app → Planner → Ask assistant দিয়ে ছোট প্রশ্ন করো। ইউজারের প্রশ্ন ও public catalog Gemini-তে যায়; ইমেইল/ঠিকানা/অর্ডার পাঠানো হয় না। AI-এর উত্তর যাচাই করতে হবে। Free tier-এ provider-এর data-use terms প্রযোজ্য।

অ্যাপের নিজস্ব সীমা: প্রতিদিন প্রতি অ্যাকাউন্ট ১০টি এবং পুরো project-এ ১০০টি AI request। Gemini-এর সীমা কম হলে তার আগেই সাময়িক সীমা আসতে পারে। AI বন্ধ থাকলেও সার্চ, কার্ট ও local budget suggestion কাজ করবে।

## ৭. GitHub থেকে নতুন সংস্করণ দেওয়া

এবারের app-এ update checker আছে; তোমার হয়ে কিছু GitHub-এ push বা publish করা হয়নি। ভবিষ্যতে:

1. নতুন সংস্করণে `android/app/build.gradle`-এর `versionCode` বাড়াও। `versionName` যেমন `2.0.2` দাও।
2. **একই applicationId ও একই signing certificate** দিয়ে APK তৈরি করো।
3. `jobayerhassan/Smart-Store`-এ নতুন public **Release** তৈরি, tag `v2.0.2`।
4. Asset হিসেবে **Smart-Store-Android.apk** আপলোড করে Release publish করো। শুধু code/README পরিবর্তন করলে updater কাজ করবে না। Draft/prerelease দেখানো হয় না।
5. ইউজার sign-in করা অ্যাপ খুললে নতুন release আছে কি না check হবে; Profile → Check for updates দিয়েও দেখা যাবে। GitHub quota বাঁচাতে ফলাফল ১ ঘণ্টা cache হয়।
6. Update বেছে নিলে browser-এ APK download খুলবে। ডাউনলোডের পর Android-এর **Install / Update** নিজে confirm করতে হবে। অ্যাপ বন্ধ থাকলে guaranteed push বা নীরবে install করা হয় না।

এই release build debuggable নয়; আগের ইনস্টলেশনের certificate বজায় রেখে সই করা হয়েছে। সেই key নিজের কাছে backup রাখো; GitHub/ZIP-এ রেখো না। সাধারণ public distribution-এর আগে নিজের release signing key ও প্রকাশনার প্রক্রিয়া স্থির করো। আলাদা certificate-এর APK পুরোনোটির ওপর update হবে না।

## ৮. চালু করার আগে দুই ফোনে পরীক্ষা

- ভিন্ন দুই customer-এর profile/address/order আলাদা কি না।
- ভুল password-এ login আটকে যায় কি না; signup confirmation ও password reset আসে কি না।
- সাধারণ customer admin-এর কাজ করতে পারে না কি না।
- Admin নতুন ছবি/দাম/stock দিলে অন্য ফোনে refresh করে দেখা যায় কি না।
- ঠিকানা দিয়ে cash-on-delivery order, owner status change, customer cancel এবং stock ফেরত।
- AI reply এবং quota/failure message; GitHub-এর পরের real release দিয়ে update prompt।

স্থানীয় যাচাই হয়েছে, কিন্তু তোমার live Supabase, SMTP, Gemini key বা physical phone-এ end-to-end যাচাই এখনো বাকি।

সূত্র: [Supabase SMTP](https://supabase.com/docs/guides/auth/auth-smtp), [Email templates](https://supabase.com/docs/guides/auth/auth-email-templates), [Function secrets](https://supabase.com/docs/guides/functions/secrets), [Gemini free pricing](https://ai.google.dev/gemini-api/docs/pricing).
