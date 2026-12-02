# Billing Pro Admin — Native Kotlin Android Application

Production-oriented native Kotlin Android Studio project (`com.billingpro.admin`) built with **Jetpack Compose**, **MVVM + Clean Architecture**, **Hilt**, **Coroutines + Flow**, **Navigation Compose**, **Room** offline cache, **DataStore** encrypted session persistence, **Firebase Authentication**, and **Firebase Realtime Database ONLY**.

## Architecture & Module Layout

```text
app/src/main/java/com/billingpro/admin/
├── app/            # Hilt Application (BillingProAdminApp) & MainActivity auth gate
├── core/           # FirebaseConfig, AppResult/UiState, AdminAuthGuard, SecureSessionManager, Dark Navy Glass Theme & Canvas Charts
├── data/           # Room Database (Entities, DAOs) & FirebaseRealtimeDataSource
├── di/             # Hilt Modules (FirebaseModule, DatabaseModule, RepositoryModule)
├── domain/         # InputValidators & domain rules
├── models/         # Shared Kotlinx-Serializable domain models
├── navigation/     # Responsive BottomBar + ModalNavigationDrawer shell
├── presentation/   # ViewModels & Jetpack Compose Screens:
│   ├── auth/       # Secure Device Provisioning & Access Denied screens
│   ├── dashboard/  # 10 KPI cards, interactive Sales Area Chart, User Donut Chart, Low-Stock alerts
│   ├── users/      # User approval, rejection, block/unblock, suspend, search & filters
│   ├── customers/  # Customer directory, purchase history, dues, CRUD with confirmation
│   ├── products/   # Product inventory, SKU, buy/sell prices, low-stock alerts, stock adjustments & history
│   ├── invoices/   # Structured invoice browser, detail view, payment history, on-demand PDF export, audited delete
│   ├── settings/   # Global WhatsApp, Call, Business info, Logo URL, Currency (default INR ₹)
│   ├── reports/    # Daily/Weekly/Monthly/Yearly sales, best sellers, stock valuation, user activity, CSV export
│   ├── backup/     # SHA-256 verified JSON backup & two-step destructive restore
│   └── audit/      # Immutable Admin action audit trail
├── repositories/   # Repository interfaces & Firebase+Room implementations
├── services/       # FirebaseSyncService, InvoicePdfGenerator, ReportExporter, BackupRestoreService
└── utils/          # CurrencyFormatter, DateUtils, DeviceInfoProvider
```

## Opening in Android Studio & Building the APK

1. Extract `BillingPro_Admin_Kotlin_Source.zip` to a local folder (e.g., `C:\Projects\BillingProAdmin`).
2. Open **Android Studio** (Ladybug / Meerkat or newer with JDK 17) and choose **Open** -> select the extracted `BillingProAdmin` folder.
3. Let Android Studio sync Gradle automatically (this downloads dependencies and generates `gradle/wrapper/gradle-wrapper.jar` if not already present; alternatively run `gradle wrapper --gradle-version 8.11.1` from a terminal with Gradle installed).
4. Review Firebase setup and deploy security rules (see `docs/FIREBASE_SETUP.md` and `docs/ADMIN_PROVISIONING.md`).
5. Build from Windows Command Prompt or PowerShell:

```bat
gradlew.bat assembleDebug
```

For a release build (configure your signing keystore in `app/build.gradle.kts` before publishing):

```bat
gradlew.bat assembleRelease
```

To run all unit tests:

```bat
gradlew.bat testDebugUnitTest
```

## Additional Documentation

- `docs/DATABASE_SCHEMA.md` — Shared Firebase Realtime Database schema for Admin Android, User Android, Admin Windows, and User Windows.
- `docs/FIREBASE_SETUP.md` — Firebase Console configuration, deploying `firebase/database.rules.json`, and rules testing instructions.
- `docs/ADMIN_PROVISIONING.md` — Secure server-side Admin provisioning workflow using `scripts/provision_admin.js`.
