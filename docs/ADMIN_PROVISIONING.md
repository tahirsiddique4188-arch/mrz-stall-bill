# Secure Admin Provisioning Guide

Billing Pro Admin never embeds Firebase Admin SDK service-account keys, hardcoded passwords, or client-side `isAdmin=true` bypasses.

## Step-by-Step Provisioning

1. **Create the Admin User in Firebase Console**:
   - Go to **Authentication -> Users -> Add user** and create the administrator account (e.g., `admin@yourdomain.com`).
   - Copy the user's **UID**.

2. **Install the Admin App & Read Device Fingerprint**:
   - Launch Billing Pro Admin on the authorized Android device.
   - Copy the **Device Hardware Fingerprint** displayed on the Secure Device Provisioning screen.

3. **Run the Server-Side Provisioning Script** (on your trusted workstation):
   - Download a Firebase Admin SDK Service Account JSON key from **Project Settings -> Service accounts -> Generate new private key** (keep this file strictly private and never commit it to Git or put it in `app/`).
   - Run:
   ```bash
   npm install firebase-admin
   export GOOGLE_APPLICATION_CREDENTIALS="/secure/path/serviceAccountKey.json"
   node scripts/provision_admin.js <ADMIN_UID> <DEVICE_ID_FINGERPRINT>
   ```

4. **Complete Device Provisioning**:
   - Paste the generated one-time **Firebase Custom Token** into the app's **Provisioning Token** tab (or sign in via the **Provisioned Admin** tab with the admin email/password).
   - The app forces a fresh ID token (`getIdToken(true)`), verifies `admin == true` and `role == "admin"`, checks `/admins/{uid}/active == true`, and verifies `/admin_devices/{uid}/{deviceId}/authorized == true`.
   - If any check fails, the app immediately blocks access and displays the **Access Denied** screen.
