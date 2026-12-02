package com.billingpro.admin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val roomJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

@Entity(tableName = "users_cache")
data class UserEntity(
    @PrimaryKey val uid: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val businessName: String,
    val role: String,
    val status: String,
    val statusReason: String,
    val registeredAt: Long,
    val updatedAt: Long,
    val lastActiveAt: Long,
    val devicePlatform: String
)

fun UserEntity.toDomain() = AppUser(
    uid, fullName, email, phone, businessName, role,
    UserStatus.fromString(status), statusReason, registeredAt, updatedAt, lastActiveAt, devicePlatform
)

fun AppUser.toEntity() = UserEntity(
    uid, fullName, email, phone, businessName, role,
    status.name, statusReason, registeredAt, updatedAt, lastActiveAt, devicePlatform
)

@Entity(tableName = "customers_cache")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val gstNumber: String,
    val totalPurchases: Double,
    val totalPaid: Double,
    val outstandingDue: Double,
    val createdAt: Long,
    val updatedAt: Long
)

fun CustomerEntity.toDomain() = Customer(
    id, ownerUid, name, phone, email, address, gstNumber,
    totalPurchases, totalPaid, outstandingDue, createdAt, updatedAt
)

fun Customer.toEntity() = CustomerEntity(
    id, ownerUid, name, phone, email, address, gstNumber,
    totalPurchases, totalPaid, outstandingDue, createdAt, updatedAt
)

@Entity(tableName = "products_cache")
data class ProductEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val sku: String,
    val category: String,
    val unit: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val quantity: Int,
    val lowStockThreshold: Int,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

fun ProductEntity.toDomain() = Product(
    id, ownerUid, name, sku, category, unit, purchasePrice, sellingPrice,
    quantity, lowStockThreshold, isActive, createdAt, updatedAt
)

fun Product.toEntity() = ProductEntity(
    id, ownerUid, name, sku, category, unit, purchasePrice, sellingPrice,
    quantity, lowStockThreshold, isActive, createdAt, updatedAt
)

@Entity(tableName = "stock_adjustments_cache")
data class StockAdjustmentEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productName: String,
    val sku: String,
    val type: String,
    val quantityDelta: Int,
    val previousQuantity: Int,
    val newQuantity: Int,
    val reason: String,
    val performedByUid: String,
    val performedByEmail: String,
    val timestamp: Long
)

fun StockAdjustmentEntity.toDomain() = StockAdjustment(
    id, productId, productName, sku, StockAdjustmentType.fromString(type),
    quantityDelta, previousQuantity, newQuantity, reason, performedByUid, performedByEmail, timestamp
)

fun StockAdjustment.toEntity() = StockAdjustmentEntity(
    id, productId, productName, sku, type.name,
    quantityDelta, previousQuantity, newQuantity, reason, performedByUid, performedByEmail, timestamp
)

@Entity(tableName = "invoices_cache")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val invoiceNumber: String,
    val ownerUid: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val itemsJson: String,
    val subtotal: Double,
    val discountAmount: Double,
    val taxAmount: Double,
    val grandTotal: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val paymentStatus: String,
    val paymentsJson: String,
    val notes: String,
    val createdAt: Long,
    val dueDate: Long
)

fun InvoiceEntity.toDomain(): Invoice {
    val parsedItems = runCatching { roomJson.decodeFromString<List<InvoiceItem>>(itemsJson) }.getOrDefault(emptyList())
    val parsedPayments = runCatching { roomJson.decodeFromString<List<PaymentRecord>>(paymentsJson) }.getOrDefault(emptyList())
    return Invoice(
        id, invoiceNumber, ownerUid, customerId, customerName, customerPhone, customerAddress,
        parsedItems, subtotal, discountAmount, taxAmount, grandTotal, paidAmount, dueAmount,
        PaymentStatus.fromString(paymentStatus), parsedPayments, notes, createdAt, dueDate
    )
}

fun Invoice.toEntity() = InvoiceEntity(
    id, invoiceNumber, ownerUid, customerId, customerName, customerPhone, customerAddress,
    roomJson.encodeToString(items), subtotal, discountAmount, taxAmount, grandTotal, paidAmount, dueAmount,
    paymentStatus.name, roomJson.encodeToString(payments), notes, createdAt, dueDate
)

@Entity(tableName = "global_settings_cache")
data class GlobalSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val whatsappNumber: String,
    val callNumber: String,
    val businessName: String,
    val businessAddress: String,
    val businessLogoUrl: String,
    val currencyCode: String,
    val currencySymbol: String,
    val defaultTaxPercent: Double,
    val invoicePrefix: String,
    val updatedAt: Long,
    val updatedByUid: String
)

fun GlobalSettingsEntity.toDomain() = GlobalSettings(
    whatsappNumber, callNumber, businessName, businessAddress, businessLogoUrl,
    currencyCode, currencySymbol, defaultTaxPercent, invoicePrefix, updatedAt, updatedByUid
)

fun GlobalSettings.toEntity() = GlobalSettingsEntity(
    1, whatsappNumber, callNumber, businessName, businessAddress, businessLogoUrl,
    currencyCode, currencySymbol, defaultTaxPercent, invoicePrefix, updatedAt, updatedByUid
)

@Entity(tableName = "audit_logs_cache")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val performedByUid: String,
    val performedByEmail: String,
    val timestamp: Long
)

fun AuditLogEntity.toDomain() = AuditLog(
    id, AuditAction.fromString(action), entityType, entityId, summary, performedByUid, performedByEmail, timestamp
)

fun AuditLog.toEntity() = AuditLogEntity(
    id, action.name, entityType, entityId, summary, performedByUid, performedByEmail, timestamp
)
