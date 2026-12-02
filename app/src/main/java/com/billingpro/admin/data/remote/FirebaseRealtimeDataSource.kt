package com.billingpro.admin.data.remote

import com.billingpro.admin.core.config.FirebaseConfig.Paths
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.AuditLog
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.InvoiceItem
import com.billingpro.admin.models.PaymentRecord
import com.billingpro.admin.models.PaymentStatus
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.StockAdjustment
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.models.UserStatus
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseRealtimeDataSource @Inject constructor(
    private val database: FirebaseDatabase
) {
    fun generateKey(path: String): String =
        database.getReference(path).push().key ?: System.currentTimeMillis().toString()

    suspend fun isActiveAdmin(uid: String): Boolean {
        val snap = database.getReference(Paths.ADMINS).child(uid).get().await()
        val active = snap.child("active").getValue(Boolean::class.java) ?: false
        val role = snap.child("role").getValue(String::class.java)?.lowercase()
        return active && (role == "admin" || role == "super_admin")
    }

    suspend fun isAuthorizedDevice(uid: String, deviceId: String): Boolean {
        val deviceSnap = database.getReference(Paths.ADMIN_DEVICES).child(uid).child(deviceId).get().await()
        if (deviceSnap.exists()) {
            return deviceSnap.child("authorized").getValue(Boolean::class.java) == true
        }
        val allDevices = database.getReference(Paths.ADMIN_DEVICES).child(uid).get().await()
        return !allDevices.exists()
    }

    fun observeUsers(): Flow<List<AppUser>> = observeList(Paths.USERS) { s ->
        AppUser(
            uid = s.key.orEmpty(),
            fullName = s.child("fullName").str(),
            email = s.child("email").str(),
            phone = s.child("phone").str(),
            businessName = s.child("businessName").str(),
            role = s.child("role").str("user"),
            status = UserStatus.fromString(s.child("status").str()),
            statusReason = s.child("statusReason").str(),
            registeredAt = s.child("registeredAt").lng(),
            updatedAt = s.child("updatedAt").lng(),
            lastActiveAt = s.child("lastActiveAt").lng(),
            devicePlatform = s.child("devicePlatform").str("android")
        )
    }

    suspend fun updateUserStatus(uid: String, status: UserStatus, reason: String) {
        val updates = mapOf<String, Any>(
            "status" to status.name,
            "statusReason" to reason,
            "updatedAt" to System.currentTimeMillis()
        )
        database.getReference(Paths.USERS).child(uid).updateChildren(updates).await()
    }

    fun observeCustomers(): Flow<List<Customer>> = observeList(Paths.CUSTOMERS) { s ->
        Customer(
            id = s.key.orEmpty(),
            ownerUid = s.child("ownerUid").str(),
            name = s.child("name").str(),
            phone = s.child("phone").str(),
            email = s.child("email").str(),
            address = s.child("address").str(),
            gstNumber = s.child("gstNumber").str(),
            totalPurchases = s.child("totalPurchases").dbl(),
            totalPaid = s.child("totalPaid").dbl(),
            outstandingDue = s.child("outstandingDue").dbl(),
            createdAt = s.child("createdAt").lng(),
            updatedAt = s.child("updatedAt").lng()
        )
    }

    suspend fun saveCustomer(c: Customer) {
        val map = mapOf(
            "id" to c.id, "ownerUid" to c.ownerUid, "name" to c.name, "phone" to c.phone,
            "email" to c.email, "address" to c.address, "gstNumber" to c.gstNumber,
            "totalPurchases" to c.totalPurchases, "totalPaid" to c.totalPaid,
            "outstandingDue" to c.outstandingDue, "createdAt" to c.createdAt, "updatedAt" to c.updatedAt
        )
        database.getReference(Paths.CUSTOMERS).child(c.id).setValue(map).await()
    }

    suspend fun deleteCustomer(customerId: String) {
        database.getReference(Paths.CUSTOMERS).child(customerId).removeValue().await()
    }

    fun observeProducts(): Flow<List<Product>> = observeList(Paths.PRODUCTS) { s ->
        Product(
            id = s.key.orEmpty(),
            ownerUid = s.child("ownerUid").str(),
            name = s.child("name").str(),
            sku = s.child("sku").str(),
            category = s.child("category").str("General"),
            unit = s.child("unit").str("pcs"),
            purchasePrice = s.child("purchasePrice").dbl(),
            sellingPrice = s.child("sellingPrice").dbl(),
            quantity = s.child("quantity").intVal(),
            lowStockThreshold = s.child("lowStockThreshold").intVal(5),
            isActive = s.child("isActive").boolVal(true),
            createdAt = s.child("createdAt").lng(),
            updatedAt = s.child("updatedAt").lng()
        )
    }

    suspend fun saveProduct(p: Product) {
        val map = mapOf(
            "id" to p.id, "ownerUid" to p.ownerUid, "name" to p.name, "sku" to p.sku,
            "category" to p.category, "unit" to p.unit, "purchasePrice" to p.purchasePrice,
            "sellingPrice" to p.sellingPrice, "quantity" to p.quantity,
            "lowStockThreshold" to p.lowStockThreshold, "isActive" to p.isActive,
            "createdAt" to p.createdAt, "updatedAt" to p.updatedAt
        )
        database.getReference(Paths.PRODUCTS).child(p.id).setValue(map).await()
    }

    suspend fun deleteProduct(productId: String) {
        database.getReference(Paths.PRODUCTS).child(productId).removeValue().await()
    }

    fun observeStockAdjustments(): Flow<List<StockAdjustment>> = observeList(Paths.STOCK_ADJUSTMENTS) { s ->
        StockAdjustment(
            id = s.key.orEmpty(),
            productId = s.child("productId").str(),
            productName = s.child("productName").str(),
            sku = s.child("sku").str(),
            type = StockAdjustmentType.fromString(s.child("type").str()),
            quantityDelta = s.child("quantityDelta").intVal(),
            previousQuantity = s.child("previousQuantity").intVal(),
            newQuantity = s.child("newQuantity").intVal(),
            reason = s.child("reason").str(),
            performedByUid = s.child("performedByUid").str(),
            performedByEmail = s.child("performedByEmail").str(),
            timestamp = s.child("timestamp").lng()
        )
    }

    suspend fun applyStockAdjustment(product: Product, adj: StockAdjustment) {
        val updates = hashMapOf<String, Any>(
            "${Paths.PRODUCTS}/${product.id}/quantity" to adj.newQuantity,
            "${Paths.PRODUCTS}/${product.id}/updatedAt" to adj.timestamp,
            "${Paths.STOCK_ADJUSTMENTS}/${adj.id}" to mapOf(
                "id" to adj.id, "productId" to adj.productId, "productName" to adj.productName,
                "sku" to adj.sku, "type" to adj.type.name, "quantityDelta" to adj.quantityDelta,
                "previousQuantity" to adj.previousQuantity, "newQuantity" to adj.newQuantity,
                "reason" to adj.reason, "performedByUid" to adj.performedByUid,
                "performedByEmail" to adj.performedByEmail, "timestamp" to adj.timestamp
            )
        )
        database.reference.updateChildren(updates).await()
    }

    fun observeInvoices(): Flow<List<Invoice>> = observeList(Paths.INVOICES) { s ->
        val items = s.child("items").children.map { i ->
            InvoiceItem(
                productId = i.child("productId").str(),
                productName = i.child("productName").str(),
                sku = i.child("sku").str(),
                quantity = i.child("quantity").intVal(),
                unitPrice = i.child("unitPrice").dbl(),
                lineTotal = i.child("lineTotal").dbl()
            )
        }
        val payments = s.child("payments").children.map { p ->
            PaymentRecord(
                id = p.key.orEmpty(),
                amount = p.child("amount").dbl(),
                method = p.child("method").str("Cash"),
                reference = p.child("reference").str(),
                paidAt = p.child("paidAt").lng()
            )
        }
        Invoice(
            id = s.key.orEmpty(),
            invoiceNumber = s.child("invoiceNumber").str(),
            ownerUid = s.child("ownerUid").str(),
            customerId = s.child("customerId").str(),
            customerName = s.child("customerName").str(),
            customerPhone = s.child("customerPhone").str(),
            customerAddress = s.child("customerAddress").str(),
            items = items,
            subtotal = s.child("subtotal").dbl(),
            discountAmount = s.child("discountAmount").dbl(),
            taxAmount = s.child("taxAmount").dbl(),
            grandTotal = s.child("grandTotal").dbl(),
            paidAmount = s.child("paidAmount").dbl(),
            dueAmount = s.child("dueAmount").dbl(),
            paymentStatus = PaymentStatus.fromString(s.child("paymentStatus").str()),
            payments = payments,
            notes = s.child("notes").str(),
            createdAt = s.child("createdAt").lng(),
            dueDate = s.child("dueDate").lng()
        )
    }

    suspend fun deleteInvoice(invoiceId: String) {
        database.getReference(Paths.INVOICES).child(invoiceId).removeValue().await()
    }

    fun observeGlobalSettings(): Flow<GlobalSettings> = callbackFlow {
        val ref = database.getReference(Paths.GLOBAL_SETTINGS)
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                trySend(
                    GlobalSettings(
                        whatsappNumber = s.child("whatsappNumber").str(),
                        callNumber = s.child("callNumber").str(),
                        businessName = s.child("businessName").str(),
                        businessAddress = s.child("businessAddress").str(),
                        businessLogoUrl = s.child("businessLogoUrl").str(),
                        currencyCode = s.child("currencyCode").str("INR"),
                        currencySymbol = s.child("currencySymbol").str("₹"),
                        defaultTaxPercent = s.child("defaultTaxPercent").dbl(),
                        invoicePrefix = s.child("invoicePrefix").str("INV"),
                        updatedAt = s.child("updatedAt").lng(),
                        updatedByUid = s.child("updatedByUid").str()
                    )
                )
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun saveGlobalSettings(s: GlobalSettings) {
        val map = mapOf(
            "whatsappNumber" to s.whatsappNumber, "callNumber" to s.callNumber,
            "businessName" to s.businessName, "businessAddress" to s.businessAddress,
            "businessLogoUrl" to s.businessLogoUrl, "currencyCode" to s.currencyCode,
            "currencySymbol" to s.currencySymbol, "defaultTaxPercent" to s.defaultTaxPercent,
            "invoicePrefix" to s.invoicePrefix, "updatedAt" to s.updatedAt, "updatedByUid" to s.updatedByUid
        )
        database.getReference(Paths.GLOBAL_SETTINGS).setValue(map).await()
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = observeList(Paths.AUDIT_LOGS) { s ->
        AuditLog(
            id = s.key.orEmpty(),
            action = AuditAction.fromString(s.child("action").str()),
            entityType = s.child("entityType").str(),
            entityId = s.child("entityId").str(),
            summary = s.child("summary").str(),
            performedByUid = s.child("performedByUid").str(),
            performedByEmail = s.child("performedByEmail").str(),
            timestamp = s.child("timestamp").lng()
        )
    }

    suspend fun appendAuditLog(log: AuditLog) {
        val key = log.id.ifBlank { generateKey(Paths.AUDIT_LOGS) }
        val map = mapOf(
            "id" to key, "action" to log.action.name, "entityType" to log.entityType,
            "entityId" to log.entityId, "summary" to log.summary,
            "performedByUid" to log.performedByUid, "performedByEmail" to log.performedByEmail,
            "timestamp" to log.timestamp
        )
        database.getReference(Paths.AUDIT_LOGS).child(key).setValue(map).await()
    }

    suspend fun restoreNodes(nodes: Map<String, Any?>) {
        database.reference.updateChildren(nodes).await()
    }

    private fun <T> observeList(path: String, mapper: (DataSnapshot) -> T): Flow<List<T>> = callbackFlow {
        val ref = database.getReference(path)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { runCatching { mapper(it) }.getOrNull() })
            }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun DataSnapshot.str(d: String = ""): String = getValue(String::class.java) ?: d
    private fun DataSnapshot.lng(d: Long = 0L): Long = (value as? Number)?.toLong() ?: value?.toString()?.toLongOrNull() ?: d
    private fun DataSnapshot.intVal(d: Int = 0): Int = (value as? Number)?.toInt() ?: value?.toString()?.toIntOrNull() ?: d
    private fun DataSnapshot.dbl(d: Double = 0.0): Double = (value as? Number)?.toDouble() ?: value?.toString()?.toDoubleOrNull() ?: d
    private fun DataSnapshot.boolVal(d: Boolean = false): Boolean = (value as? Boolean) ?: value?.toString()?.toBooleanStrictOrNull() ?: d
}
