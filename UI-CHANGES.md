# Smart Store — White UI update

Base: SmartStore-Photo2.zip from this conversation.

Scope: customer Home, shared product cards, app surface colors, icons and bottom navigation.

## কী পরিবর্তন হয়েছে

- Light-mode background `#FFFFFF`; one deep green accent `#246347`, neutral borders and quieter cards.
- Clean header, search/scan controls and consistent native line icons; no extra icon dependency.
- One contained banner instead of peeking banners; existing remote artwork, swipe and destinations retained.
- Discovery products use horizontally scrollable rows. Everyday products use two phone columns, three/four on wider containers, and fewer with large system text.
- Clear product name, pack, price and cart controls; reference-photo and demo-price labels retained.
- Bottom navigation retains Home, Categories, Planner, Cart and Profile; content padding follows its measured height.
- Existing Planner, Recipe to Basket, Family Essentials, Pantry, saved lists, search, OCR, orders and backend modules are retained.

## ছোট Home সংশোধন

- Deals show products with a real `old_price > price` value. Removed the countdown that restarted on each render.
- Deal buttons use the shared quantity/stock rules, so adding does not reset an existing quantity to one.
- Buy Again is shown for actual delivered purchase history instead of arbitrary products.
- An empty selected filter shows its empty state rather than silently displaying all products.
- Smart Refill uses the existing search matcher and dairy/egg category, adding at most one milk and one egg SKU when available. Its message does not promise both when only one is available.

## Modified source files

All paths below are relative to `android/app/src/main/`.

| File | Change |
| --- | --- |
| `java/member3catalog/HomeScreen.java` | Clean Home sections, icons, readable cards, small adjacent Home fixes |
| `java/member3catalog/HomeBannerCarousel.java` | Contained responsive banner, existing interactions retained |
| `java/member3catalog/ProductCards.java` | Shared cards, adaptive grid, readable cart controls |
| `java/member5core/Ui.java` | White light theme, matching green, neutral shared components |
| `java/member5core/ArtView.java` | Consistent native search, scan, clock, tag, layers and calendar icons |
| `java/member5core/StoreActivity.java` | Theme redraw, flat navigation and measured bottom spacing |
| `res/values/colors.xml` | Matching startup colors |
| `res/values/styles.xml` | Light navigation bar icons |

## New files

- `UI-CHANGES.md` — this handoff and manual test checklist.
- `docs/WHITE-UI-STATIC-VALIDATION.json` — source validation results.
- `docs/WHITE-UI.patch` — source changes relative to Photo2.

## ব্যবহার

1. Extract this ZIP into a new folder; open `Smart-Store-App/android` in Android Studio.
2. Keep your existing local `store-config.properties` and signing setup. No new key, dependency or environment setting is required by this UI change.
3. Build/install locally. If a dark/system appearance is selected, use Profile → Appearance / থিম → Light → Apply theme to see the white style.
4. If your local project has newer unrelated changes, merge the patch/source files instead of replacing those newer changes wholesale.

## SQL

No new SQL or live database migration is required. Existing SQL files in the project are retained from the baseline and do not need to be rerun for this UI update.

## Source validation

- The six modified Java files passed `javalang` syntax parsing.
- The two modified XML files parsed successfully.
- Existing top-level public method signatures were retained. ScreenHost calls, the search matcher signature, new icon keys and Home navigation tags were reviewed.
- Backend/database and other unmodified source files were compared with the original ZIP and retained byte-for-byte.
- This is static source validation, not Android compilation or runtime validation. No Gradle build, APK/AAB, emulator, SDK download, full test suite, live SQL or GitHub push was performed.

## APK বানানোর পর ছোট checklist

- Open Home in Light; check white background, header/address, banner, category shortcuts and all five bottom tabs.
- Try Bengali and large system text; scroll to the bottom and confirm the navigation does not cover content.
- Search for egg/shampoo; open Scan List and product details; check pack, photo, reference/demo labels and price.
- Add a deal already in the cart; check increment/decrement, stock exhaustion and quantity limit.
- Swipe/tap banners and scroll product rows; test empty offers/filter and delivered-order Buy Again.
- Open Planner, Recipe to Basket, Family Essentials, Pantry and saved lists; confirm their existing actions remain reachable.
- Switch Light → Dark → Light and restart the app.

## Known limits

- APK compilation, phone screenshots, layout measurements and live actions remain for your local verification.
- Missing product photo URLs and artwork baked into remote banners are unchanged. This UI update does not provide the remaining product photographs.
- The existing Live Budget guide still uses the source's ৳1,500 amount. This phase does not add budget configuration.
- The separate admin/customer architecture and deeper planner/catalog business logic are outside this Home UI phase.
