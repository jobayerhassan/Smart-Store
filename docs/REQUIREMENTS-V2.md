# Smart Store 2.0 — requirements and acceptance checklist

This is a compact requirements supplement, not a claim of formal SRS certification. Actors: Customer, Store Owner, Supabase Auth, Gemini service and GitHub Releases.

| ID | Requirement | Acceptance |
| --- | --- | --- |
| AUTH-01 | Register, verify email, sign in and reset password | Registered credentials work across devices; wrong password fails; recovery code cannot be reused |
| AUTH-02 | Only the provisioned owner manages the store | Customer cannot assign role through signup metadata or invoke admin RPCs |
| HOME-01 | Home search, automatic/swipe banners and five shortcuts | Search opens matching products; every shortcut opens its collection |
| NAV-01 | Center icon labels and replace Shop with Categories | Labels sit below icons on small and standard screen widths |
| CAT-01 | Category grid before product list | Eleven main categories have icons; tapping shows relevant banner, subcategories and products |
| CAT-02 | Sort/filter/brands/favourites | Price filters and sorts work; saved products persist for the account |
| PROFILE-01 | Personal information and contact | Name/phone editable, email-change confirmation, configured support actions |
| ADDRESS-01 | Home/Office/Other address book | Full address saves, edits, deletes, becomes default and is selectable during checkout; no map |
| ORDER-01 | Authoritative checkout | Server determines prices, locks stock, uses idempotency and saves immutable address/items |
| ORDER-02 | Customer and owner order views | Each customer sees own orders; owner sees store orders and valid fulfillment actions |
| ADMIN-01 | Catalog, stock, photos, banners and support | Owner edits reach another customer after refresh; ordinary customers cannot upload |
| AI-01 | Free-tier Gemini via backend | Key stays server-side; authenticated bounded requests; friendly quota/failure responses |
| PLAN-01 | Local budget and pantry | Valid budgets give within-budget suggestions; pantry displays expiry reminders |
| UPDATE-01 | GitHub release checker | Higher stable semantic version with correct APK asset produces a user-confirmed download prompt |
| UX-01 | Responsive native interface | Network work stays off UI thread, images are bounded/cached, small transitions respect animation setting |
| TEAM-01 | Understandable modular source | Feature folders, code map, setup guide and equal five-member workload |

Operating limits: Android 8+, internet required for online accounts/orders/AI; explicit local preview; small-store whole-catalog snapshots; latest 200 orders; no payment gateway or courier integration. Deployment-dependent acceptance must be checked on the owner's live project after setup.
