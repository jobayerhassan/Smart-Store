<p align="center">
  <img src="./banner.svg" width="850">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17%2B-orange?style=flat-square&logo=openjdk&logoColor=white">
  <img alt="UI: Android Views (Java + XML)" src="https://img.shields.io/badge/UI-Android%20Views%20%28Java%20%2B%20XML%29-blue?style=flat-square&logo=android&logoColor=white">
  <img alt="Database: Supabase (PostgreSQL)" src="https://img.shields.io/badge/Database-Supabase%20%28PostgreSQL%29-336791?style=flat-square&logo=postgresql&logoColor=white">
  <img src="https://img.shields.io/badge/Paradigm-OOP-6f42c1?style=flat-square">
  <img src="https://img.shields.io/badge/AI-Gemini-b088f2?style=flat-square">
  <img alt="Status: Developed" src="https://img.shields.io/badge/Status-Developed-brightgreen?style=flat-square">
</p>

<p align="center"><b>Plan groceries, browse the catalog and shop from one Android app.</b></p>

---

## Table of Contents

- [About the Project](#about-the-project)
- [Key Features](#key-features)
- [App Screenshots](#app-screenshots)
- [Tech Stack](#tech-stack)
- [System Architecture](#system-architecture)
- [OOP Implementation](#oop-implementation)
- [UML Class Diagram](#uml-class-diagram)
- [Database Design](#database-design)
- [Project Structure](#project-structure)
- [Installation and Setup](#installation-and-setup)
- [Team](#team)
- [Future Improvements](#future-improvements)

---

## About the Project

**Smart Store** is a native Android grocery app developed as a university Object-Oriented Programming lab project at Daffodil International University. It combines grocery shopping, meal and family budget planning, and store administration. Shoppers can compare available products, prepare a basket and place cash-on-delivery orders. Store staff use a role-based dashboard to manage catalog and order operations.

## Key Features

| Area | What the app supports |
|---|---|
| Accounts | Email/password and Google sign-in with Supabase Auth, saved sessions and role-based routing |
| Storefront | Home, categories, catalog search and filtering |
| Smart Assistant | Grocery questions and recipe ingredient suggestions through Gemini. The app reviews suggested items against the catalog before they enter the cart |
| Shopping Planner | Recipe-to-basket flow, family budget planning and shopping-list scanning with on-device OCR and a cloud fallback |
| Cart and Orders | Quantity adjustments, delivery address selection, cash-on-delivery checkout and order history |
| Store Admin | Role-protected dashboard, sales summaries, product and stock management, and order operations |
| Eco Wallet | Android demonstration of reusable-container return and refund states |

## App Screenshots

<p align="center">
  <img src="android/docs/v2/01-login.png" width="29%" alt="Smart Store login">
  <img src="android/docs/v2/02-home.png" width="29%" alt="Smart Store home">
  <img src="android/docs/v2/03-categories.png" width="29%" alt="Smart Store categories">
</p>

These repository screenshots show an earlier Android build.

## Tech Stack

| Component | Technology |
|---|---|
| Android client | Java 17, Android Views and XML layouts |
| Build | Android Gradle Plugin and Gradle Wrapper |
| Authentication | Supabase Auth |
| Backend and database | Supabase REST/RPC, PostgreSQL and TypeScript Edge Functions |
| Assistant and OCR | Gemini API for shopping assistance and cloud OCR fallback, with Google ML Kit for on-device OCR |
| Unit tests | JUnit and Robolectric |

## System Architecture

```mermaid
flowchart TD
    Screens["Android Views and XML layouts"] --> Host["StoreActivity"]
    Host --> Repo["StoreRepository"]
    Repo --> Auth["Supabase Auth"]
    Repo --> RPC["Supabase REST and RPC"]
    Repo --> Edge["Supabase Edge Functions"]
    RPC --> DB[("PostgreSQL")]
    Edge --> Auth
    Edge --> Gemini["Gemini API"]
```

`StoreActivity` hosts navigation and coordinates background work. `StoreRepository` handles authenticated requests for the UI. PostgreSQL functions handle store operations and enforce access rules. Edge Functions verify sessions and call Gemini using server-side credentials.

## OOP Implementation

| Concept | Example from the Android source |
|---|---|
| Encapsulation | `StoreActivity` keeps its `StoreRepository` field private and exposes it through `repository()` |
| Abstraction | `ScreenHost` defines the contract implemented by `StoreActivity` |
| Inheritance | `StoreActivity` extends Android's `Activity`, and `StoreImage` extends `FrameLayout` |
| Polymorphism | `EcoContainer` delegates return and refund behavior to its current `ContainerState` implementation |
| Repository pattern | `StoreRepository` groups backend calls used by the app screens |
| Exception handling | `Http.Failure` represents HTTP failures. `StoreRepository.AdminApiFailure` represents admin API failures |

## UML Class Diagram

### Android app host

```mermaid
classDiagram
    class Activity
    class ScreenHost {
        <<interface>>
    }
    class StoreActivity {
        -StoreRepository repo
        +repository() StoreRepository
    }
    class StoreRepository
    Activity <|-- StoreActivity
    ScreenHost <|.. StoreActivity
    StoreActivity --> StoreRepository : holds
```

### Eco Wallet state pattern

The classes below are nested types declared in `EcoWalletScreen`.

```mermaid
classDiagram
    direction TB
    class EcoContainer {
        -ContainerState state
    }
    class ContainerState {
        <<interface>>
        +returnContainer(EcoContainer container)
        +approveRefund(EcoContainer container, Wallet wallet)
    }
    class IssuedState
    class ReturnedState
    class RefundedState
    EcoContainer --> ContainerState : current state
    ContainerState <|.. IssuedState
    ContainerState <|.. ReturnedState
    ContainerState <|.. RefundedState
```

## Database Design

| PostgreSQL table | Purpose |
|---|---|
| `auth.users` | Supabase Auth identities |
| `store_private.accounts` | Store account data |
| `store_private.staff_allowlist` | Eligibility for staff access |
| `store_private.catalog` and `store_private.content` | Product catalog and storefront content |
| `store_private.orders` and `store_private.cart_receipts` | Orders and checkout records |
| `store_private.admin_product_meta` and `store_private.admin_stock_movements` | Admin product metadata and stock history |

See [the base schema](backend/database/001-schema.sql) and [admin operations migration](backend/database/010-admin-operations.sql) for the full definitions.

## Project Structure

| Path | Contents |
|---|---|
| `android/app/src/main/java/member1backend/` | Account and admin screens, repository, HTTP, JSON and secure sessions |
| `android/app/src/main/java/member2account/` | Login, onboarding, demo store and Eco Wallet |
| `android/app/src/main/java/member3catalog/` | Home, categories, catalog, product cards and notifications |
| `android/app/src/main/java/member4shopping/` | Planner, list scanning, cart and orders |
| `android/app/src/main/java/member5core/` | Android app host, theme, language and custom views |
| `android/app/src/main/res/` and `android/app/src/main/assets/` | Android resources and bundled catalog |
| `android/app/src/test/java/` | Android unit tests |
| `backend/database/` | PostgreSQL schema, migrations and seed data |
| `backend/functions/` and `backend/tests/` | Supabase Edge Functions and backend tests |
| `docs/` and `scripts/` | Documentation and build/catalog utilities |

The Android Gradle module uses `android/app/src/` as its source tree. The top-level `src/member5core/` contains a separate copy outside the app module.

## Installation and Setup

1. Open `android/` in Android Studio, select JDK 17 and sync Gradle.
2. For live services, copy `android/store-config.example.properties` to `android/store-config.properties` and fill in the project's public client settings. Follow the [backend guide](backend/README.md) to configure Supabase Auth, the database and Edge Functions.
3. Build and run the `app` module. For local checks, run `./gradlew :app:testDebugUnitTest :app:lintRelease` from `android/`. On Windows, use `gradlew.bat`.

See the [Android setup guide](android/README.md) for SDK requirements, packaging and APK location.

## Team

| Member | Responsibility |
|---|---|
| 1 — Jobayer Hossen | Core backend, store admin and account management |
| 2 — Ishtiak Inan | Authentication, onboarding, offline preview and Eco Wallet |
| 3 — Nafisa | Storefront, catalog filtering and alerts |
| 4 — Tafhim Hossain | Smart Planner, family budget, shopping lists, cart and orders |
| 5 — Nowshad Islam | App host, navigation, themes and custom graphics |

## Future Improvements

- Integrate a payment provider alongside cash on delivery.
- Add delivery tracking and push notifications.
- Expand automated testing across customer and admin workflows.

---

<p align="center">Built with Java ❤️ — OOP Lab Project, Daffodil International University</p>
