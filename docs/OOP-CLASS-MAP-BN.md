# Java OOP class map

বর্তমান class ও relationship দেখতে [UML](UML.md) দেখুন। নাম ও package ধরে দায়িত্ব [Member tasks](../MEMBER_TASKS.md)-এ দেওয়া আছে।

| Concept | Actual implementation |
| --- | --- |
| Abstraction ও inheritance | `GroceryPlanner` reusable input validation এবং `generate()` workflow দেয়। `RecipePlanner` ও `HouseholdPlanner` আলাদা `populate()` implementation দেয়। |
| Polymorphism | `generate()` abstract planner-এর subclass method ডাকে। `StoreActivity` নিজে Android `Activity` ও `ScreenHost` implementation। |
| Encapsulation ও composition | `StoreRepository` session, transport এবং snapshot state আলাদা রাখে। `PlannerDraft` একটি plan-এর requirements ধরে এবং `PlannerEngine.Result` coverage records ধরে। |
| Exception ও worker | `Http.Failure` network errors বহন করে। `StoreActivity.task()` background work চালায় ও UI callback-এ ফল দেখায়। |
| Database state | Eco container state এবং payout ledger PostgreSQL-এ থাকে। Wallet UI সেই verified server data দেখায়। |
