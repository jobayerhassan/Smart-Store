# Smart Store — Project Structure

This document describes the repository layout for the Smart Store Android OOP project. The Android application uses **Java 17**, namespace/application ID **`bd.edu.smartstore`**, and Supabase for its hosted database and Edge Functions.

## Repository layout

```text
Smart-Store/
├── README.md                         # Project overview and main setup guide
├── MEMBER_TASKS.md                   # Final five-member workload and Git workflow
├── FINAL-STATUS-BN.md                # Project status summary in Bangla
├── CHANGELOG-2.2.0.md                # Earlier release notes
├── CHANGELOG-2.3.0.md                # Current release notes
├── Build-Android.cmd                 # Windows Android build entry point
│
├── android/                          # Native Android application (Java 17)
│   ├── app/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/
│   │   │   │   │   ├── member1backend/ # Repository, HTTP, JSON, session, catalog
│   │   │   │   │   ├── member2account/ # Login, account, onboarding, wallet
│   │   │   │   │   ├── member3catalog/ # Home, category and catalog screens
│   │   │   │   │   ├── member4shopping/ # Planner, shopping list, cart and orders
│   │   │   │   │   └── member5core/    # Activity host, UI, theme and custom views
│   │   │   │   ├── res/                # Android layouts, drawables, values and icons
│   │   │   │   ├── assets/             # Bundled catalog data
│   │   │   │   └── AndroidManifest.xml
│   │   │   └── test/java/              # Four maintained Java test files
│   │   ├── build.gradle                # App namespace, SDKs, Java 17 and dependencies
│   │   └── proguard-rules.pro
│   ├── gradle/wrapper/                 # Gradle wrapper JAR and version configuration
│   ├── build.gradle                    # Android Gradle Plugin configuration
│   ├── settings.gradle                 # Gradle project and repositories
│   ├── gradle.properties               # Gradle build settings
│   ├── gradlew / gradlew.bat           # Wrapper launchers
│   └── store-config.example.properties # Configuration template
│
├── backend/                           # Supabase backend (not Android Java source)
│   ├── database/                       # SQL schema, seed data, policies and migrations
│   ├── functions/                      # Supabase Edge Functions (TypeScript)
│   ├── tests/                          # Backend tests
│   ├── config.toml
│   └── README.md
│
├── docs/                               # Architecture, setup and academic documentation
│   ├── CODE-MAP.md
│   ├── OOP-CLASS-MAP-BN.md
│   ├── PROJECT-STRUCTURE.md
│   ├── LIVE-SETUP-BN.md
│   └── ...
│
└── scripts/                            # Repeatable build and catalog scripts
    ├── build-android.ps1
    ├── generate-catalog.cjs
    └── package-v2.ps1
```

The tree is a guide to the main maintained folders; some documentation, Android resources and screenshot assets are omitted from the abbreviated view.

## Java source-folder rule

The five directories under `android/app/src/main/java/` are the project's **physical package folders**. They are not a one-to-one representation of the five members' logical workload ownership.

- Keep all 34 main Java files in their existing physical folders.
- Keep all four Java test files in their existing test folders.
- Do not move a Java file to make the folder number match its logical owner.
- Do not change package declarations as part of workload/documentation updates.
- Use `MEMBER_TASKS.md` for the authoritative logical owner of each Java file and its actual source path.

This rule protects package-private access, package-level dependencies and test assumptions.

## What belongs where?

| Folder/file | Responsibility |
|---|---|
| `android/app/src/main/java/` | Android application logic and UI in Java 17 |
| `android/app/src/test/java/` | Maintained Java tests |
| `android/app/src/main/res/` | Android resources such as XML, images and icons |
| `android/app/src/main/assets/` | App-bundled data assets |
| `android/gradle/` | Gradle wrapper files required for reproducible builds |
| `backend/database/` | PostgreSQL/Supabase SQL |
| `backend/functions/` | Supabase Edge Functions written in TypeScript |
| `backend/tests/` | Backend-side tests |
| `docs/` | Project maps, architecture and setup guides |
| `scripts/` | Repeatable developer/build utilities |

## Local files intentionally excluded from the clean ZIP

The following items are machine-specific, generated or reproducible and are not needed in a source handoff:

- `android/local.properties`: contains a developer-specific Android SDK path. Android Studio/Gradle recreates it for each machine.
- `android/store-config.properties`: local public-client build configuration; copy it from the included example template.
- `.gradle/` and `build/`: Gradle caches and generated build outputs. Gradle recreates them during the next build.
- `.idea/` and `*.iml`: local IDE workspace metadata. Android Studio can recreate these.
- `.class`, `.dex`, `.apk` and `.aab` outputs: compiled artifacts. Build a fresh APK from the included source.
- OS metadata and temporary files such as `.DS_Store`, `Thumbs.db`, logs and temporary files.

The Gradle wrapper itself (`gradle/wrapper/gradle-wrapper.jar`, `gradlew`, `gradlew.bat`, and wrapper properties) is retained because it is required to run the project's configured Gradle version.

## Supabase configuration and secrets

`android/store-config.properties` is intentionally excluded from this source ZIP and ignored by Git because it is a local build configuration file. Copy `android/store-config.example.properties` to that name on your own computer and enter the public Supabase URL and publishable key. The example template is included.

Never put a Supabase service-role key, database password, Gemini API key, private signing key or other privileged secret in Android source, client configuration or a public repository. Configure privileged values through the relevant Supabase server-side secret settings.

## Build from a clean checkout

1. Install JDK 17 and Android Studio with the required Android SDK platform/build tools.
2. Open the `android/` folder in Android Studio, or use the included Gradle wrapper from that folder.
3. Allow Gradle to download dependencies and regenerate local build/cache directories.
4. Run the Android app or execute the project's documented build script.
5. Follow `docs/LIVE-SETUP-BN.md` for Supabase database, Auth and Edge Function setup.

A clean source ZIP intentionally excludes prebuilt APKs and local SDK paths. The first build on a new computer therefore performs a fresh Gradle configuration and compilation.
