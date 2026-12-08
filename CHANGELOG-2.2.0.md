# Smart Store 2.2.0 — Home + Scan List refresh

## Implemented

- Removed the Home preview/demo banner from the production-style layout.
- Removed Orders from the Home header; **My Orders** now lives in Profile.
- Added a Home notification bell with active-order count and a Notifications screen.
- Simplified Home search: product search + one **Scan List** action only.
- Banner carousel now advances every **3 seconds**, loops continuously, supports manual left/right swipe, updates indicators, and restarts the timer after interaction.
- Removed the duplicate Planner promotion from Home.
- Added **Buy Again** from recent delivered customer orders when history exists; it hides cleanly when there is no history.
- Updated product cards with discount badge, old-price strike-through, wishlist, stock state and clear Add button.
- Preserved bottom navigation: Home / Categories / Planner / Cart / Profile.
- Profile now leads with My Orders, Addresses, Wishlist, Account Information, Help & Support and Logout; Notifications are not duplicated there.
- Added shopping-list camera/gallery flow with on-device OCR, catalog matching, quantity/unit parsing, review controls, unmatched-item list, and Add All to Cart.
- Added common Bangla grocery aliases and Bangla numeral normalization for matching.
- Added optional authenticated Gemini OCR fallback through `scan-shopping-list` for difficult handwriting/Bangla; the Gemini key remains in Supabase Secrets.
- Preserved Supabase Auth, Google OAuth callback `bd.edu.smartstore://login-callback`, admin/customer routing, persistent sessions, cart/order security and existing Gemini assistant.

## Deployment note

No database schema migration is required for these UI changes. For enhanced Bangla/handwriting Scan List support, deploy `backend/functions/scan-shopping-list/index.ts` with JWT gateway verification OFF. It reuses the existing `GEMINI_API_KEY` secret.
