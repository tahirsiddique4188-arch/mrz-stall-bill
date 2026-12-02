# Firebase Setup & Security Rules Deployment

**Note:** Security rules in `firebase/database.rules.json` are included in this repository but are **NOT** automatically deployed. Follow the steps below to deploy and test them in your Firebase project (`secret-chat-abcd8`).

## 1. Verify Android App Registration in Firebase Console
1. Open [Firebase Console](https://console.firebase.google.com/) and select project **`secret-chat-abcd8`**.
2. Go to **Project Settings -> Your apps -> Add app -> Android**.
3. Register package name: `com.billingpro.admin`.
4. Download the generated `google-services.json` and replace `app/google-services.json` if Firebase assigns a new Android `mobilesdk_app_id`.
5. Enable **Authentication -> Sign-in method -> Email/Password** (used for provisioned Admin accounts alongside Custom Tokens).
6. Confirm **Realtime Database** is active at `https://secret-chat-abcd8-default-rtdb.firebaseio.com`.

## 2. Deploy Security Rules
Option A — Firebase Console:
1. Open **Realtime Database -> Rules**.
2. Copy the entire contents of `firebase/database.rules.json`.
3. Click **Publish**.

Option B — Firebase CLI:
```bash
firebase login
firebase use secret-chat-abcd8
firebase deploy --only database
```

## 3. Testing Security Rules (Rules Playground / Emulator Suite)
Test all of the following cases in **Firebase Console -> Realtime Database -> Rules Playground**:

1. **Unauthenticated Read Denied**: Auth = Unauthenticated, Path = `/users`, Read -> **DENIED**.
2. **Normal User Cannot Read All Users**: Auth = `{ uid: "user1" }`, Path = `/users`, Read -> **DENIED**.
3. **Pending User Cannot Read Customers/Products/Invoices**: User `user1` with `/users/user1/status = "PENDING"`, Path = `/customers/c1`, Read -> **DENIED**.
4. **Approved User Isolated to Own Records**: User `user1` with `status = "APPROVED"` reading `/customers/c1` where `ownerUid = "user2"` -> **DENIED**; where `ownerUid = "user1"` -> **ALLOWED**.
5. **User Cannot Self-Approve or Escalate Role**: User `user1` updating `/users/user1/status` to `"APPROVED"` -> **DENIED**.
6. **Verified Admin Access**: Auth = `{ uid: "admin1", token: { admin: true, role: "admin" } }` with `/admins/admin1/active = true`, Path = `/users`, Read/Write -> **ALLOWED**.
7. **Audit Log Immutability**: Verified Admin creating new `/audit_logs/log1` -> **ALLOWED**; modifying or deleting existing `/audit_logs/log1` -> **DENIED**.
