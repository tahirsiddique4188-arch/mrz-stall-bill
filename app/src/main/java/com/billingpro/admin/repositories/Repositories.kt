package com.billingpro.admin.repositories

import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.models.AdminAuthState
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.AuditLog
import com.billingpro.admin.models.BackupPayload
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.DashboardMetrics
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.ReportPeriod
import com.billingpro.admin.models.SalesReport
import com.billingpro.admin.models.StockAdjustment
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.models.UserStatus
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeAuthState(): Flow<AdminAuthState>
    suspend fun verifyCurrentAdminSession(): AdminAuthState
    suspend fun provisionWithCustomToken(customToken: String): AdminAuthState
    suspend fun provisionWithAdminCredentials(email: String, password: String): AdminAuthState
    suspend fun signOut()
    fun currentAdminUid(): String
    fun currentAdminEmail(): String
}

interface AuditLogRepository {
    fun observeAuditLogs(): Flow<List<AuditLog>>
    suspend fun recordAction(action: AuditAction, entityType: String, entityId: String, summary: String): AppResult<Unit>
}

interface UserRepository {
    fun observeUsers(): Flow<List<AppUser>>
    suspend fun updateUserStatus(user: AppUser, newStatus: UserStatus, reason: String = ""): AppResult<Unit>
}

interface CustomerRepository {
    fun observeCustomers(): Flow<List<Customer>>
    suspend fun saveCustomer(customer: Customer, isNew: Boolean): AppResult<Unit>
    suspend fun deleteCustomer(customer: Customer): AppResult<Unit>
}

interface ProductRepository {
    fun observeProducts(): Flow<List<Product>>
    fun observeStockAdjustments(): Flow<List<StockAdjustment>>
    suspend fun saveProduct(product: Product, isNew: Boolean): AppResult<Unit>
    suspend fun deleteProduct(product: Product): AppResult<Unit>
    suspend fun adjustStock(product: Product, type: StockAdjustmentType, quantityDelta: Int, reason: String): AppResult<Unit>
}

interface InvoiceRepository {
    fun observeInvoices(): Flow<List<Invoice>>
    suspend fun deleteInvoice(invoice: Invoice, reason: String): AppResult<Unit>
}

interface SettingsRepository {
    fun observeGlobalSettings(): Flow<GlobalSettings>
    suspend fun saveGlobalSettings(settings: GlobalSettings): AppResult<Unit>
}

interface DashboardRepository {
    fun observeDashboardMetrics(): Flow<DashboardMetrics>
}

interface ReportRepository {
    fun observeSalesReport(period: ReportPeriod): Flow<SalesReport>
}

interface BackupRepository {
    suspend fun buildBackupPayload(): AppResult<BackupPayload>
    suspend fun restoreBackupPayload(payload: BackupPayload): AppResult<Unit>
}
