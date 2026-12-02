/**
 * Billing Pro Admin — Server-Side Provisioning Script
 *
 * IMPORTANT: Run this script ONLY on a trusted administrator workstation or backend server.
 * NEVER bundle Firebase Admin SDK service-account credentials inside the Android application.
 *
 * Usage:
 *   npm install firebase-admin
 *   export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
 *   node scripts/provision_admin.js <ADMIN_UID> [OPTIONAL_DEVICE_ID]
 */

const admin = require('firebase-admin');

const uid = process.argv[2];
const deviceId = process.argv[3];

if (!uid) {
  console.error('Usage: node scripts/provision_admin.js <ADMIN_UID> [OPTIONAL_DEVICE_ID]');
  process.exit(1);
}

admin.initializeApp({
  databaseURL: 'https://secret-chat-abcd8-default-rtdb.firebaseio.com',
});

async function main() {
  // 1. Set trusted server-side Firebase Custom Claims
  await admin.auth().setCustomUserClaims(uid, {
    admin: true,
    role: 'admin',
  });

  // 2. Register active Admin record in /admins/{uid}
  const db = admin.database();
  await db.ref(`admins/${uid}`).set({
    active: true,
    role: 'admin',
    provisionedAt: Date.now(),
  });

  // 3. Optionally bind specific Android device hardware fingerprint
  if (deviceId) {
    await db.ref(`admin_devices/${uid}/${deviceId}`).set({
      authorized: true,
      boundAt: Date.now(),
    });
    console.log(`Bound device ID ${deviceId} to Admin UID ${uid}.`);
  }

  // 4. Generate a one-time Firebase Custom Token for Admin device provisioning
  const customToken = await admin.auth().createCustomToken(uid, {
    admin: true,
    role: 'admin',
  });

  console.log('\nAdmin provisioning completed successfully.');
  console.log('Paste this one-time Custom Token into the Billing Pro Admin provisioning screen:\n');
  console.log(customToken);
  process.exit(0);
}

main().catch((err) => {
  console.error('Provisioning failed:', err);
  process.exit(1);
});
