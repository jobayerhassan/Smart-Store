# Smart Store — Dashboard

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

## সেটআপ

ডেটাবেসের সংস্করণ ও অ্যাডমিন মডিউল যাচাই করতে [ডেটাবেস গাইড](../backend/database/README.md) দেখুন।
