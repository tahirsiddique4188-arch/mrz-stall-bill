package com.billingpro.admin.models

import kotlinx.serialization.Serializable

@Serializable
data class AdminSession(
    val uid: String = "",
    val email: String = "",
    val deviceId: String = "",
    val lastVerifiedAt: Long = 0L
)

sealed interface AdminAuthState {
    data object Checking : AdminAuthState
    data class ProvisioningRequired(val deviceId: String, val deviceName: String) : AdminAuthState
    data class Authorized(val session: AdminSession) : AdminAuthState
    data class AccessDenied(val reason: String, val deviceId: String, val email: String? = null) : AdminAuthState
}

@Serializable
enum class UserStatus {
    PENDING,
    APPROVED,
    REJECTED,
    BLOCKED,
    SUSPENDED;

    companion object {
        fun fromString(value: String?): UserStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}

@Serializable
data class AppUser(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val businessName: String = "",
    val role: String = "user",
    val status: UserStatus = UserStatus.PENDING,
    val statusReason: String = "",
    val registeredAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastActiveAt: Long = 0L,
    val devicePlatform: String = "android"
)

@Serializable
data class Customer(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val gstNumber: String = "",
    val totalPurchases: Double = 0.0,
    val totalPaid: Double = 0.0,
    val outstandingDue: Double = 0.0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class Product(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = "General",
    val unit: String = "pcs",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val quantity: Int = 0,
    val lowStockThreshold: Int = 5,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isLowStock: Boolean get() = quantity <= lowStockThreshold
    val isOutOfStock: Boolean get() = quantity <= 0
}

@Serializable
enum class StockAdjustmentType {
    STOCK_IN,
    STOCK_OUT,
    CORRECTION;

    companion object {
        fun fromString(value: String?): StockAdjustmentType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CORRECTION
    }
}

@Serializable
data class StockAdjustment(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val type: StockAdjustmentType = StockAdjustmentType.STOCK_IN,
    val quantityDelta: Int = 0,
    val previousQuantity: Int = 0,
    val newQuantity: Int = 0,
    val reason: String = "",
    val performedByUid: String = "",
    val performedByEmail: String = "",
    val timestamp: Long = 0L
)

@Serializable
enum class PaymentStatus {
    PAID,
    PARTIAL,
    UNPAID,
    OVERDUE;

    companion object {
        fun fromString(value: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNPAID
    }
}

@Serializable
data class InvoiceItem(
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val quantity: Int = 0,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Serializable
data class PaymentRecord(
    val id: String = "",
    val amount: Double = 0.0,
    val method: String = "Cash",
    val reference: String = "",
    val paidAt: Long = 0L
)

@Serializable
data class Invoice(
    val id: String = "",
    val invoiceNumber: String = "",
    val ownerUid: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val items: List<InvoiceItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val payments: List<PaymentRecord> = emptyList(),
    val notes: String = "",
    val createdAt: Long = 0L,
    val dueDate: Long = 0L
)

@Serializable
data class GlobalSettings(
    val whatsappNumber: String = "",
    val callNumber: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val businessLogoUrl: String = "",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val defaultTaxPercent: Double = 0.0,
    val invoicePrefix: String = "INV",
    val updatedAt: Long = 0L,
    val updatedByUid: String = ""
)

@Serializable
enum class AuditAction {
    USER_APPROVED,
    USER_REJECTED,
    USER_BLOCKED,
    USER_UNBLOCKED,
    USER_SUSPENDED,
    CUSTOMER_CREATED,
    CUSTOMER_UPDATED,
    CUSTOMER_DELETED,
    PRODUCT_CREATED,
    PRODUCT_UPDATED,
    PRODUCT_DELETED,
    STOCK_ADJUSTED,
    INVOICE_DELETED,
    SETTINGS_UPDATED,
    BACKUP_CREATED,
    BACKUP_RESTORED;

    companion object {
        fun fromString(value: String?): AuditAction =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SETTINGS_UPDATED
    }
}

@Serializable
data class AuditLog(
    val id: String = "",
    val action: AuditAction = AuditAction.SETTINGS_UPDATED,
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    val performedByUid: String = "",
    val performedByEmail: String = "",
    val timestamp: Long = 0L
)

data class SalesChartPoint(
    val label: String,
    val amount: Double,
    val timestamp: Long
)

data class DashboardMetrics(
    val totalUsers: Int = 0,
    val pendingUsers: Int = 0,
    val approvedUsers: Int = 0,
    val blockedUsers: Int = 0,
    val totalCustomers: Int = 0,
    val totalProducts: Int = 0,
    val totalInvoices: Int = 0,
    val totalSales: Double = 0.0,
    val totalDueAmount: Double = 0.0,
    val lowStockProductsCount: Int = 0,
    val lowStockProducts: List<Product> = emptyList(),
    val recentSalesTrend: List<SalesChartPoint> = emptyList()
)

data class BestSellingProduct(
    val productId: String,
    val productName: String,
    val sku: String,
    val unitsSold: Int,
    val totalRevenue: Double
)

data class StockReportSummary(
    val totalProducts: Int = 0,
    val totalUnitsInStock: Int = 0,
    val totalInventoryCostValue: Double = 0.0,
    val totalInventoryRetailValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0
)

data class UserActivitySummary(
    val totalUsers: Int = 0,
    val approvedUsers: Int = 0,
    val pendingUsers: Int = 0,
    val blockedOrSuspendedUsers: Int = 0,
    val activeLast7Days: Int = 0,
    val totalAdminActionsInRange: Int = 0
)

enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    ALL_TIME("All Time")
}

data class SalesReport(
    val period: ReportPeriod = ReportPeriod.MONTHLY,
    val dailySales: Double = 0.0,
    val weeklySales: Double = 0.0,
    val monthlySales: Double = 0.0,
    val yearlySales: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val totalOutstandingDues: Double = 0.0,
    val invoiceCountInPeriod: Int = 0,
    val bestSellingProducts: List<BestSellingProduct> = emptyList(),
    val stockSummary: StockReportSummary = StockReportSummary(),
    val userActivity: UserActivitySummary = UserActivitySummary(),
    val trendPoints: List<SalesChartPoint> = emptyList()
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val createdAt: Long = 0L,
    val createdByEmail: String = "",
    val checksumSha256: String = "",
    val users: Map<String, AppUser> = emptyMap(),
    val customers: Map<String, Customer> = emptyMap(),
    val products: Map<String, Product> = emptyMap(),
    val stockAdjustments: Map<String, StockAdjustment> = emptyMap(),
    val invoices: Map<String, Invoice> = emptyMap(),
    val globalSettings: GlobalSettings = GlobalSettings()
)
