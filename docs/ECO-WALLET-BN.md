# Eco Wallet — বাস্তব container-return flow

## এই পরিবর্তন কী করে

আগের local ৳50 balance, বানানো container list, customer-এর নিজে container issue করা এবং নিজে cashback approve করা সরানো হয়েছে। পুরোনো SharedPreferences-এর demonstration balance/import করা হয় না। Wallet-এর balance Supabase ledger থেকে আসে। Database error হলে “unavailable” দেখায়; একটি বানানো balance দেখায় না।

এখানে Eco Wallet হলো **ফেরতযোগ্য container deposit-এর credit**। এটি promotional bonus, ব্যাংক account বা checkout payment method নয়। কোনো cashback rate বানিয়ে দেওয়া হয়নি। Store যে deposit সত্যিই পেয়েছে, সেই recorded amount-ই physical return-এর পর credit হয়।

## Setup

Existing Smart Store project-এর SQL Editor-এ root `Eco-Wallet.sql` সম্পূর্ণ review করে চালাতে হবে। একই SQL আছে `backend/database/012-eco-wallet.sql`-এ। এটি নতুন private tables/RPCs তৈরি করে; sample rows বা opening balance যোগ করে না। Existing customer/admin RPCs বা order totals replace করে না। এই source phase-এ live migration চালানো হয়নি।

Supabase publishable key এবং বর্তমান signed-in session-ই ব্যবহার হবে। নতুন secret/service-role key app-এ লাগবে না।

## কাজের ধাপ

1. Customer-এর order delivered হলে Admin → Manage → Eco containers & returns খোলো।
2. **Record issued container**-এ delivered order number, physical container-এর label, পাওয়া refundable deposit এবং deposit receipt reference দাও। Deposit সত্যিই পেয়েছ—এই confirmation ছাড়া entry save হবে না।
3. Customer-এর Eco Wallet-এ container দেখা যাবে। Customer **Request a return** করতে পারবে; এতে শুধু request তৈরি হবে, টাকা credit হবে না।
4. Store physical container গ্রহণ করার পর admin **Verify received container** দিয়ে গ্রহণের confirmation দেয়। তখন recorded deposit ঠিক একবার customer ledger-এ credit হয়। আগে request না করেও store walk-in physical return verify করতে পারে।
5. Store customer-কে cash/bKash/Nagad/bank/other পদ্ধতিতে টাকা দেওয়ার পরে **Customer wallet & payout history → Record payout already made** ব্যবহার করবে। Unique receipt/transaction reference প্রয়োজন। এই button নিজে money transfer করে না।
6. Customer transaction history-তে verified credit এবং recorded payout দেখতে পাবে। আগের records pagination দিয়ে দেখা যায়।

## Integrity rules

- Customer কেবল নিজের container ও ledger দেখতে পারে। Customer কখনো issue/verify/payout করতে পারে না।
- Admin authorization server-side existing store role থেকে যাচাই হয়।
- State: `ISSUED → RETURN_REQUESTED → CREDITED`; সরাসরি admin-verified physical return-এ `ISSUED → CREDITED` অনুমোদিত।
- Duplicate request retry একই response দেয়। একই request ID অন্য payload-এ ব্যবহার করা যায় না। একই container দ্বিতীয়বার credit হয় না।
- Credit-এর বেশি payout এবং একই payment receipt দ্বিতীয়বার record করা যায় না। Ledger writes customer-level transaction lock দিয়ে serialize হয়।
- Container ও ledger tables private, RLS enabled; direct client table access নেই।

## যাচাই

Lightweight Java syntax parsing এবং SQL/PLpgSQL parsing পাস করেছে। Isolated PGlite-এ populated delivered order দিয়ে issue → customer request → admin verification → partial/full payout flow সহ **28টি focused check পাস করেছে**। ফলাফল `ECO-WALLET-VALIDATION.json`-এ আছে।

Live PostgREST/authenticated session, Android compilation, ফোনে screen/dialog এবং deployment-এর পর বাস্তব workflow user verification বাকি। কোনো Gradle build, APK, emulator, full test suite বা live database write করা হয়নি।

## সীমাবদ্ধতা

- Checkout-এ wallet credit দিয়ে payment বা automatic discount এই phase-এ যোগ করা হয়নি।
- Bank/bKash/Nagad API যুক্ত নয়; admin শুধু ইতিমধ্যে হওয়া payout record করে।
- Eco deposit/payout ledger আলাদা। এটি existing grocery sales/payment totals-এ যোগ হয় না; deposit-কে sales revenue ধরা হয়নি।
- Customer-facing balance ও records শুধুমাত্র successful server response-এর পরে দেখানো হয়। Setup না থাকলে আগে SQL deploy করতে হবে।
