> Historical guide for an earlier admin release. For Admin UI 3 / 2.3.1 and the current missing-helper repair, follow [Modern-Admin.md](../Modern-Admin.md). The older database diagnosis below is a dated snapshot.

# Smart Store — Admin update

এই source archive আগের **SmartStore-White.zip**-এর ওপর তৈরি। সাদা background, green accent এবং আগে করা customer/planner/catalog/photo পরিবর্তনগুলো baseline হিসেবে রাখা হয়েছে। এই phase-এর কাজ হলো আলাদা store administration workflow তৈরি করা।

**APK build, emulator, full test suite, GitHub push বা live Supabase migration করা হয়নি।** তুমি নিজের Windows computer-এর Android Studio দিয়ে build ও device testing করবে।

## আগে কী ঘাটতি ছিল

আগের admin screen-এ ছোট summary, product edit, order status, banner ও কিছু settings ছিল। Shopping navigation-এর সঙ্গে admin navigation মিশে যাচ্ছিল। Supplier থেকে কেনা মাল, বাকির হিসাব, expense, payment/refund, stock পরিবর্তনের কারণ এবং তারিখ ধরে report-এর পূর্ণ workflow ছিল না। পুরোনো product form থেকে quantity overwrite হলে নতুন order-এর পর stock ভুল হওয়ার ঝুঁকিও ছিল।

এবার মূল navigation হলো **Dashboard · Products · Orders · Reports · Manage**। অনুমোদিত ADMIN account এই workspace পাবে; customer account আগের shopping navigation পাবে। Admin-এর জন্য planner/cart/category-shopping tabs দেখানো হয় না। Product categories manage করার ব্যবস্থা Manage-এর মধ্যে রয়েছে।

## কী কী করা হয়েছে

| অংশ | ব্যবহার |
| --- | --- |
| Dashboard | Today / 7 days / 30 days / custom dates, delivered sales, recorded receipts/refunds, operating expense, supplier due, known-cost profit, open orders এবং stock alerts |
| Products | Server pagination; name/Bangla name/SKU/barcode/brand search; active, hidden, low/out of stock, missing photo এবং expiry filters |
| Product form | Name, description, category/subcategory, brand, pack/unit, SKU/barcode, selling/original price, private buying cost, reorder level, earliest expiry, HTTPS photo/upload এবং visibility |
| Catalog review | Seed/sample price, stock ও reference photo verified করার explicit checks; actual inventory দেখে তবেই mark করতে হবে |
| Stock | Opening stock শুধু নতুন product-এ; existing stock-এর জন্য signed adjustment ও কারণ; stale balance reject; damage/expiry quantity reduction; movement history |
| Categories | Main category/subcategory add/edit; ব্যবহৃত category বা child আছে এমন category delete আটকানো |
| Suppliers | Supplier contact, version-protected edit এবং active/inactive status |
| Purchases | Supplier invoice, এক receipt-এ সর্বোচ্চ ৫০টি আলাদা product, pack quantity/cost, payment ও due; received goods confirm করলে stock বাড়ে |
| Supplier payments | ইতিমধ্যে দেওয়া payment record; বাকি টাকার বেশি দেওয়া হিসেবে record করা বন্ধ; invoice payment history |
| Orders | Server pagination, search, date/status/customer filter; customer/address/items; valid fulfillment transitions এবং allowed cancellation |
| Customer payments | CASH/BKASH/NAGAD/BANK/CARD/OTHER ledger entry, reference/history; unpaid amount-এর বেশি record করা বন্ধ |
| Returns/refunds | Delivered order-এর partial item return, original selling price-এ calculation, paid-balance/returned-quantity checks এবং optional saleable restock; cancelled order-এর recorded cash refund |
| Expenses | Category/date/amount/note, ভুল expense reason দিয়ে void; original history থাকে |
| Customers | Contact, order count, delivered purchase total এবং ঐ customer-এর order list; role পরিবর্তনের control নেই |
| Reports | Dhaka time অনুযায়ী daily delivered sales, top products, purchases, known cost of sales, refunds, expenses, supplier due, CSV export |
| Receipts | Admin tap করলে store/customer/order/payment/refund তথ্য দিয়ে multi-page PDF receipt; Android share/save chooser |
| Manage | Banner, shop/contact/address/hours/delivery note, category, supplier, purchase, expense, customer, stock/audit history, admin account ও sign out |
| Data protection | প্রত্যেক admin RPC-তে বর্তমান backend role check; private cost/finance customer snapshot-এ যায় না; request ID দিয়ে exact retry deduplication; stale form ও transaction guards |

## প্রথমে যেভাবে চালু করবে

1. **বর্তমান working project-এর backup রেখে** নতুন `SmartStore-Admin.zip` extract করো। নতুন ZIP-এ সম্পূর্ণ project আছে। Android Studio-তে এর `Smart-Store-App/android` folder open করবে। শুধু নতুন Java file পুরোনো project-এ কপি করলে cross-file পরিবর্তন বাদ পড়তে পারে।
2. আগের store database সচল থাকলে Supabase → সঠিক project → **SQL Editor → New query** খোলো। দেওয়া **`Admin.sql`**-এর সম্পূর্ণ text paste করে Run করো। ZIP-এর `backend/database/010-admin-operations.sql` একই file; **একটি copy run করলেই হবে**। এটি নতুন admin tables/functions/triggers যোগ করে এবং transaction-এ চলে। এই admin phase-এর জন্য পুরোনো catalog/photo SQL আবার run করতে হবে না।
3. Existing Supabase URL/public client key configuration রাখো। Android-এ service-role key যোগ করবে না। এই phase-এ নতুন Android dependency বা নতুন AI key লাগবে না। Product-photo upload আগের `product-images` storage bucket/policy ব্যবহার করে।
4. Backend-এ অনুমোদিত ADMIN account দিয়ে sign out/sign in করো, অথবা **Manage → Admin account → Refresh account access** ব্যবহার করো। Project-এর existing server allowlist/legacy owner mechanism বজায় আছে। শুধু নতুন email দিয়ে login করলেই admin হওয়া যাবে না। অনুমোদিত account customer হলে existing allowlist configuration যাচাই করতে হবে; app-এর profile থেকে role বদলাবে না।
5. Android Studio দিয়ে APK build করে নিজে install করো। SQL apply না করলে admin page-এ database update-এর প্রয়োজন জানানো হবে।
6. আগে **Manage → Store settings**, product-এর actual cost/stock/reorder/expiry এবং supplier information পূরণ করো। তারপর real invoice বা customer payment record করো। Existing sample stock/price/photo-কে যাচাই ছাড়া বাস্তব তথ্য ধরে নিও না।

নতুন খালি Supabase project হলে আগে existing setup guide-এর base schema/content/auth setup প্রয়োজন। `Admin.sql` একা সম্পূর্ণ store database তৈরি করে না। পুরোনো `000-DEPLOY-ALL.sql` bundle-এ এই নতুন admin migration অন্তর্ভুক্ত নেই।

## হিসাব বুঝে ব্যবহার করবে

- **Purchase receipt:** quantity হলো store-এর selling pack-এর সংখ্যা। `1 kg` pack-এর ১০টি মানে ১০ pack; unit cost-ও প্রতি pack। Supplier invoice number একই supplier-এর জন্য unique। Mal receive হওয়ার আগে received goods checkbox দেবে না।
- **Buying cost:** supplier receipt known stock-এর cost-এর সঙ্গে weighted average করে। পুরোনো stock-এর cost অজানা থাকলে নতুন purchase দিয়ে সেই পুরোনো cost বানিয়ে দেওয়া হয় না। Product form-এ actual cost যাচাই করে দাও।
- **Historical profit:** migration-এর আগে order-এ cost snapshot না থাকলে পরে current cost লিখে পুরোনো order-এর profit অনুমান করা হয় না। Relevant cost অনুপস্থিত হলে profit `Not available` থাকবে। নতুন order-এর cost privately freeze করা হয়; order cancel বা saleable return হলে সেই original cost অনুযায়ী inventory cost adjust হয়।
- **Sales বনাম cash:** delivered order total হলো sales; received payment ও cash refund আলাদা record। Supplier purchase expense-এর সঙ্গে দ্বিতীয়বার গণনা করা হয় না। Daily/top-product sales gross delivered sales; sales return আলাদা metric। Report-এর “How these figures are calculated” link-এ calculation notes আছে।
- **তারিখ:** নতুন delivery-এর actual timestamp রাখা হয়। পুরোনো delivered order-এর delivery date জানা না থাকলে order-created date ব্যবহার করে তার সীমাবদ্ধতা দেখায়। Reports Bangladesh time ব্যবহার করে। Supplier due, available stock ও pending order বর্তমান balance; date filter সব global balance-কে historical balance বানায় না।
- **Returns:** delivered item-এর refund recorded payment-এর মধ্যে হতে হবে। Unpaid receivable-only return/credit note এই phase-এ নেই। Cancelled order-এর stock cancellation-এই ফেরে; তার cash refund আবার stock বাড়ায় না। Saleable item ফেরত পেলেই শুধু restock select করবে।
- **Stock loss:** damage/expiry/manual stock adjustment stock history বদলায়; monetary write-off নিজে expense-এ record করতে হবে যদি operating result-এ তা অন্তর্ভুক্ত করতে চাও। একই loss দ্বিতীয়বার expense করবে না। এটি পূর্ণ double-entry/tax accounting system নয়।
- **Uncertain network result:** save করার পর connection lost হলে unchanged form retry-তে একই request ID ব্যবহার হয়। Form বন্ধ করে নতুন payment/purchase করার আগে history দেখে নাও—আগের record commit হয়ে থাকতে পারে।
- **Corrections:** expenses reason দিয়ে void করা যায়। Supplier invoices ও payments history হিসেবে রাখা হয়; purchase/payment reversal automation নেই। ভুল quantity stock adjustment দিয়ে সংশোধন হলেও সেটি পুরোনো supplier invoice/due বদলায় না। প্রকৃত invoice/payment correction লাগলে database owner-এর controlled correction প্রয়োজন।

## পরিবর্তিত ও নতুন source files

| অবস্থা | File | কাজ |
| --- | --- | --- |
| Modified | `android/app/src/main/java/member1backend/AdminScreens.java` | Dashboard, reports, management, account, settings, CSV, banner integration |
| Modified | `android/app/src/main/java/member1backend/StoreRepository.java` | Admin query/mutation transport, authorization guard, receipt/refresh behavior |
| Modified | `android/app/src/main/java/member5core/StoreActivity.java` | Role-specific navigation, cold-load recovery, bounded long dialogs, task state for queued admin reads |
| Modified | `android/app/src/main/res/xml/file_paths.xml` | Explicit PDF/CSV share path |
| New | `android/app/src/main/java/member1backend/AdminUi.java` | Admin loading, stale-result guard, input/date validation and mutation helpers |
| New | `android/app/src/main/java/member1backend/AdminInventoryScreens.java` | Product, category, stock and expiry management |
| New | `android/app/src/main/java/member1backend/AdminOperationsScreens.java` | Suppliers, purchases, supplier payments, expenses, customers and histories |
| New | `android/app/src/main/java/member1backend/AdminOrderScreens.java` | Order status, payments, returns and cancelled-payment refunds |
| New | `android/app/src/main/java/member1backend/AdminReceipt.java` | On-demand PDF receipt |
| New | `backend/database/010-admin-operations.sql` | Private admin schema, triggers, query/mutation RPCs |

Documentation: `README.md`, `backend/database/README.md`, `docs/ADMIN-API.md`, এই guide এবং `docs/ADMIN-VALIDATION.json`। আগের customer feature files, catalog seeds, photo SQL ও planner migration এই phase-এ বদলানো হয়নি। Shared Activity-র routing/dialog পরিবর্তনের কারণে customer screen-ও device-এ regression check করবে।

## কী যাচাই করা হয়েছে

- Changed/new Java files syntax-parsed; imports/helper calls and cross-file interfaces reviewed। এটি Android compiler বা Gradle build-এর বিকল্প নয়।
- Changed XML well-formedness এবং FileProvider path/authority integration checked।
- SQL ও PL/pgSQL static parsing।
- **আলাদা local PostgreSQL fixture-এ focused checks:** migration দুইবার apply, anonymous/customer denial, private cost isolation, সব admin query section, unchanged checkout, duplicate request/invoice protection, stale product/stock edits, purchase/supplier due, overpayment rejection, cancellation average cost, partial refund/stock/cash/profit এবং expense void। এটি live Supabase project নয়; real multi-session concurrency, PostgREST/Auth/Storage integration পরীক্ষা হয়নি।
- পূর্ণ validation record `docs/ADMIN-VALIDATION.json`-এ আছে।

## APK build-এর পরে ছোট test checklist

1. Customer দিয়ে login: Home/Categories/Planner/Cart/Profile আছে এবং admin page নেই। Approved admin দিয়ে login: পাঁচটি admin tab আছে; customer cart/planner tab নেই। Sign out ও back button দিয়ে পুরোনো account-এর screen ফেরে না।
2. Product add/edit, photo upload, Bangla name/description, hide/unhide, category, reorder ও expiry filter। Keyboard খোলা অবস্থায় form-এর নিচের Save button পৌঁছানো যায় কি না দেখো।
3. Test supplier ও invoice record করে stock increase এবং due দেখো; বাকি payment record করো। Same invoice/overpayment reject হয় কি না দেখো।
4. Customer order place → admin status update → payment record → delivered → one-item return/refund। Another paid order early cancel করে stock একবারই ফেরে এবং cash refund আলাদা হয় কি না দেখো।
5. Expense add/void; আজকের sales/cash/refund/expense report মিলাও। Missing historical cost-এ profit শূন্য বানিয়ে না দেখিয়ে unavailable হয় কি না দেখো।
6. CSV/PDF export করে ফোনে খুলে Bangla text/long order/line wrap/amount যাচাই করো। Slow/offline network ও retry, dialog close/reopen, large text ও landscape পরীক্ষা করো।
7. Customer product search/photo/detail, cart/checkout, pantry ও planner আগের মতো কাজ করে কি না দ্রুত যাচাই করো।

## জানা সীমাবদ্ধতা

- APK compile/install ও physical-device layout/PDF sharing এখনো তোমার যাচাই প্রয়োজন। সবকিছু build হয়েছে বা production-ready—এমন দাবি করা হচ্ছে না।
- Payment ledger bKash/Nagad/card দিয়ে নিজে টাকা নেয় বা ফেরত দেয় না; actual payment হওয়ার পর record করতে হবে।
- Full supplier returns, invoice/payment reversal UI, unpaid customer credit returns, tax/VAT accounting, payroll, physical POS/barcode hardware, courier API এবং granular cashier/manager permission editor যোগ করা হয়নি।
- Expiry একটি product-এর earliest date manually রাখা; batch-wise stock, FEFO ও automated supplier replenishment নেই।
- Admin list server-paginated হলেও existing customer/catalog snapshot architecture অপরিবর্তিত। Multi-store/large-load capacity benchmark করা হয়নি।
- এই admin update নতুন করে সব product-এর real photo/real বাজারদর সরবরাহ করে না। Existing catalog/photo coverage retained; missing-photo filter ও edit/upload দিয়ে পরের correction সহজ হয়েছে।

## Implementation references

Security-definer functions/explicit grants: https://supabase.com/docs/guides/database/functions
Private data/RLS: https://supabase.com/docs/guides/database/postgres/row-level-security
PostgreSQL row locks: https://www.postgresql.org/docs/current/explicit-locking.html
Isolated fixture runner API: https://pglite.dev/docs/api
