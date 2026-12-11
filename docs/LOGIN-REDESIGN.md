# Login reference redesign — 30 September 2026

This change updates the presentation of the existing Java Android login screen to follow the supplied cream/green grocery reference. It is not a new application or a replacement authentication system.

## Files and purpose

| File | Change |
| --- | --- |
| `android/app/src/main/res/layout/screen_login.xml` | New responsive XML layout: existing logo, tagline, split welcome/basket hero, rounded white form card, icon fields, eye control, gradient sign-in button, OR divider, Google presentation and signup strip. The existing activity supplies scrolling. |
| `android/app/src/main/res/values/login_design.xml` | Login-only colours, dimensions, strings and field styling. Shared screens retain their existing theme. |
| `android/app/src/main/res/drawable/login_*.xml` | Native cream/green decorative background, card/input/button shapes, email/lock/eye/account/Google icons. |
| `android/app/src/main/res/drawable-nodpi/login_grocery_basket.png` | New transparent grocery photo asset used in the hero. The old cart image is retained for other screens. |
| [LoginScreen.java](../android/app/src/main/java/member2account/LoginScreen.java) | Inflates XML and binds the existing login, recovery, signup, visibility and owner-menu handlers to their corresponding IDs. |
| [LoginHero.java](../android/app/src/main/java/member2account/LoginHero.java) | Displays the local basket image while retaining gentle floating motion and lifecycle cleanup. |
| [LoginLogoView.java](../android/app/src/main/java/member2account/LoginLogoView.java) | XML adapter reusing the existing `ArtView` leaf artwork with its existing FOREST colour. Does not recreate the logo. |
| [StoreActivity.java](../android/app/src/main/java/member5core/StoreActivity.java) | Login-only outer padding/background adjusted so the new XML layout controls its own spacing. |
| [LoginFlowTest.java](../android/app/src/test/java/member2account/LoginFlowTest.java) | Layout/scrolling, bindings, errors, password visibility, recovery/signup, animation and non-functional Google safety checks. |

No new dependencies, Kotlin, Compose or alternative navigation system were added. `ArtView.java`, `StoreRepository.java`, `Http.java` and `AccountScreens.java` are byte-for-byte unchanged from the start of this visual redesign. Existing roles and post-login navigation remain in place. The unconfigured development build retains its secondary owner menu; no demo-login button appears in the main form.

## Manual configuration

Email/password login continues to require the owner's Supabase connection, schema and email delivery setup described in `LIVE-SETUP-BN.md`. This visual task does not configure those services.

**Google authentication did not exist in the project.** Its requested button is a UI element that explicitly reports that Google sign-in is not yet available; it never creates a session or redirects to a fake login. Making it functional is a separate authentication change, requiring:

1. A Google Cloud OAuth consent configuration and OAuth client credentials.
2. Google enabled in Supabase Auth, with the correct client ID, server-side client secret and callback URI.
3. An Android sign-in integration and secure callback/session handling, with allowed mobile redirect URLs if a browser OAuth flow is chosen.

See the official [Supabase Google guide](https://supabase.com/docs/guides/auth/social-login/auth-google) and [mobile redirect guide](https://supabase.com/docs/guides/auth/native-mobile-deep-linking). No Google secret belongs in the APK.

## Generated asset record

Tool: built-in `image_gen` via the `imagegen` skill, with the supplied image used as a visual reference. No paid API key or external SDK was introduced. Final project file: `android/app/src/main/res/drawable-nodpi/login_grocery_basket.png`.

Final prompt:

> Create ONLY a photorealistic grocery basket product cutout for the Smart Store Android login screen, inspired by the grocery basket in the attached reference. This is a reusable raster asset, NOT a whole UI or screenshot. A dark forest green plastic handbasket seen from slightly above and front-right, filled with a golden baguette standing high on left, fresh curly green lettuce, broccoli, red tomatoes, yellow bell pepper, a small milk bottle with blue cap, a bunch of bananas and green spring onions. One tomato and small leaves at base on the right. Rich realistic materials, premium grocery advertising photography, soft daylight, natural gentle contact shadow beneath basket. Entire basket and groceries visible, centered with modest safe margin. Fully transparent background including around handles and groceries. No room, no scenery, no colored background. No words, no letters, NO LOGO OR MARK ON THE BASKET. Preserve the existing app's logo by not generating any logo. Main silhouette vertically balanced like the basket occupying right half of the supplied login reference. Output one square high quality transparent PNG.

Device screenshots in the delivery are actual native-view test renders, not the reference image or an image-generation mockup. Physical-phone and live-account verification remain separate from local rendering and regression tests.

## Final verification

Release assembly succeeded. The 25 focused login/auth/navigation tests passed across the combined run and final targeted rerun; release lint has zero errors (39 advisories). The current logo and authentication/account files passed a SHA-256 preservation check. Small and tall native-view renders are included in `android/docs/v2/`. See `android/VERIFICATION.md` for exact scope and remaining physical-device/live-service checks.
