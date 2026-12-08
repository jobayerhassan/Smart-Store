# Third-party notices

- The Android app uses the Android platform libraries and a native SQLite database supplied by the operating system.
- AndroidX Core is used for secure temporary FileProvider camera URIs under the AndroidX license terms.
- Google ML Kit Text Recognition is bundled for on-device shopping-list OCR under Google's SDK terms; no Gemini key is bundled in the APK.
- `desugar_jdk_libs` 2.1.5 provides compatibility implementations for Java library APIs under its upstream licenses, including GPLv2 with the Classpath Exception and Apache 2.0 components. See https://github.com/google/desugar_jdk_libs for source and license notices.
- Gradle Wrapper/Gradle are licensed under Apache License 2.0; https://github.com/gradle/gradle.
- Android Gradle Plugin is an Android build tool; https://android.googlesource.com/platform/tools/base/.
- JUnit 4.13.2 (Eclipse Public License 1.0) and Robolectric 4.14.1 (MIT) are test-only dependencies and are not packaged in the APK.
- PGlite 0.3.14 (Apache 2.0, with PostgreSQL under the PostgreSQL License) is used only for local backend tests; it is not included in the APK or source ZIP. See https://github.com/electric-sql/pglite.
- Supabase and Gemini are optional external services governed by their providers' terms. Gemini is used only through authenticated Supabase Edge Functions; no Gemini secret key is bundled in the APK.
- The grocery-cart PNG was generated for this project. The product illustrations and adaptive launcher icon are project-authored Canvas/vector artwork. They do not depict a retailer's logo or branded packaging.
- The transparent login grocery-basket PNG was generated for this project from the user's visual reference. It contains no logo; the login header reuses the existing Smart Store artwork. The Google mark identifies the requested, currently unconfigured Google sign-in UI and is not Smart Store branding.

Android SDK, JDK and Gradle download caches are not included in the source ZIP. This file does not impose a new license on the user's project source.
