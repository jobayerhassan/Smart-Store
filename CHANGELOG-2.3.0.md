# Smart Store 2.3.0 — UI Polish Release

## Planner
- Rebuilt Planner as a clean planning hub with a compact hero and consistent action cards.
- Added professional entry points for Recipe to Basket, Family Essentials, Budget Rescue, Freshness Basket, Quick Add to Plan, and Smart Assistant.
- Recipe and family planning use the current live catalog, stock, pack sizes, and prices when matching ingredients.
- Freshness Basket uses pantry best-before dates and clearly handles missing date data.
- Smart Assistant continues to use the existing secure Supabase Edge Function; no Gemini secret is stored in Android.

## Profile
- Redesigned Profile into a clearer My Profile dashboard.
- Added a modern identity card, quick actions for Orders, Addresses and Wishlist, Account section, and Support & Settings section.
- Notifications are intentionally not duplicated in Profile because Home already owns the notification entry point.
- Existing Help & Support, Refresh Store, System Status, Update Checker, Admin management, and Sign Out remain functional.

## Cart
- Rebuilt Cart with aligned typography, larger product imagery, stock state, compact quantity control, icon-only remove action, and a clear Order Summary.
- Delivery remains free/COD according to the existing checkout logic.
- Real product savings are shown only when an old price is actually higher than the current price.
- Added a stronger Proceed to Checkout CTA and secure-checkout reassurance.
- Added a polished empty-cart state.

## Preserved
- Supabase authentication and database flows.
- Google OAuth callback `bd.edu.smartstore://login-callback`.
- Admin/customer role security.
- Shopping-list scanner and OCR/Gemini fallback.
- Cart/order server-side validation and idempotent checkout.
- Home Scan List, 3-second banner carousel, Buy Again, categories and recommendations.
