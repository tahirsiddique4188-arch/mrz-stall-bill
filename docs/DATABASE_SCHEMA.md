# Shared Firebase Realtime Database Schema (v1)

This schema is shared identically across all four Billing Pro applications:
1. **Billing Pro Admin Android** (`com.billingpro.admin`)
2. **Billing Pro User Android**
3. **Billing Pro Admin Windows**
4. **Billing Pro User Windows**

**Database URL:** `https://secret-chat-abcd8-default-rtdb.firebaseio.com`

---

## Top-Level Nodes

| Path | Purpose | Admin Access | Approved User Access | Pending/Blocked User |
| :--- | :--- | :--- | :--- | :--- |
| `/admins/{uid}` | Active Admin registry managed by Admin SDK | Self read only | Denied | Denied |
| `/admin_devices/{uid}/{deviceId}` | Optional device hardware fingerprint allowlist | Self read only | Denied | Denied |
| `/users/{uid}` | Registered user profiles & approval status | Read/Write all | Self read; create once as `PENDING` | Self read only |
| `/customers/{customerId}` | Customer directory & balance summary | Full Read/Write | Read/Write where `ownerUid == auth.uid` | Denied |
| `/products/{productId}` | Product catalog & stock levels | Full Read/Write | Read/Write where `ownerUid == auth.uid` | Denied |
| `/stock_adjustments/{adjustmentId}` | Immutable stock adjustment ledger | Read / Append-only | Denied | Denied |
| `/invoices/{invoiceId}` | Structured invoice records (no stored PDFs) | Full Read/Write | Read/Write where `ownerUid == auth.uid` (no delete) | Denied |
| `/global_settings` | Business identity, WhatsApp/Call numbers, currency | Full Read/Write | Read-only | Denied |
| `/audit_logs/{logId}` | Immutable Admin audit trail | Read / Append-only | Denied | Denied |

---

## Field Definitions

### 1. `/users/{uid}`
- `uid` (`string`): Firebase Auth UID
- `fullName` (`string`): User full name
- `email` (`string`): Email address
- `phone` (`string`): Contact phone
- `businessName` (`string`): User's shop/business name
- `role` (`string`): Always `"user"` (Admin privileges are strictly in custom claims + `/admins/{uid}`)
- `status` (`string`): `"PENDING"` | `"APPROVED"` | `"REJECTED"` | `"BLOCKED"` | `"SUSPENDED"`
- `statusReason` (`string`): Optional Admin note
- `registeredAt` (`number`): Epoch milliseconds
- `updatedAt` (`number`): Epoch milliseconds
- `lastActiveAt` (`number`): Epoch milliseconds
- `devicePlatform` (`string`): `"android"` | `"windows"`

### 2. `/customers/{customerId}`
- `id`, `ownerUid`, `name`, `phone`, `email`, `address`, `gstNumber` (`string`)
- `totalPurchases`, `totalPaid`, `outstandingDue` (`number`)
- `createdAt`, `updatedAt` (`number`)

### 3. `/products/{productId}`
- `id`, `ownerUid`, `name`, `sku`, `category`, `unit` (`string`)
- `purchasePrice`, `sellingPrice` (`number`)
- `quantity`, `lowStockThreshold` (`number`, integer >= 0)
- `isActive` (`boolean`)
- `createdAt`, `updatedAt` (`number`)

### 4. `/stock_adjustments/{adjustmentId}`
- `id`, `productId`, `productName`, `sku`, `reason`, `performedByUid`, `performedByEmail` (`string`)
- `type` (`string`): `"STOCK_IN"` | `"STOCK_OUT"` | `"CORRECTION"`
- `quantityDelta`, `previousQuantity`, `newQuantity` (`number`)
- `timestamp` (`number`)

### 5. `/invoices/{invoiceId}`
- `id`, `invoiceNumber`, `ownerUid`, `customerId`, `customerName`, `customerPhone`, `customerAddress`, `notes` (`string`)
- `items` (`array<InvoiceItem>`): `{ productId, productName, sku, quantity, unitPrice, lineTotal }`
- `subtotal`, `discountAmount`, `taxAmount`, `grandTotal`, `paidAmount`, `dueAmount` (`number`)
- `paymentStatus` (`string`): `"PAID"` | `"PARTIAL"` | `"UNPAID"` | `"OVERDUE"`
- `payments` (`map<paymentId, PaymentRecord>`): `{ id, amount, method, reference, paidAt }`
- `createdAt`, `dueDate` (`number`)

### 6. `/global_settings`
- `whatsappNumber`, `callNumber`, `businessName`, `businessAddress`, `businessLogoUrl` (`string`)
- `currencyCode` (`string`, default `"INR"`)
- `currencySymbol` (`string`, default `"₹"`)
- `defaultTaxPercent` (`number`)
- `invoicePrefix` (`string`, default `"INV"`)
- `updatedAt` (`number`), `updatedByUid` (`string`)

### 7. `/audit_logs/{logId}`
- `id`, `action`, `entityType`, `entityId`, `summary`, `performedByUid`, `performedByEmail` (`string`)
- `timestamp` (`number`)

## Synchronization Rules
1. All clients attach Realtime Database listeners after confirming Auth & status (`APPROVED` for User apps; verified custom claims + active `/admins/{uid}` for Admin apps).
2. Local Room cache (Android) or SQLite cache (Windows) mirrors the live Firebase snapshots for instant offline reads.
3. Invoices are always stored as structured JSON records; PDFs are rendered on-demand on the client device and never stored permanently in Firebase.
