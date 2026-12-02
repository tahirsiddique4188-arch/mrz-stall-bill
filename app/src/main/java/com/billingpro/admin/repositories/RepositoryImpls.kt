package com.billingpro.admin.repositories

import com.billingpro.admin.core.config.FirebaseConfig.Paths
import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.core.security.AdminAuthGuard
import com.billingpro.admin.core.security.SecureSessionManager
import com.billingpro.admin.data.local.dao.AuditLogDao
import com.billingpro.admin.data.local.dao.CustomerDao
import com.billingpro.admin.data.local.dao.GlobalSettingsDao
import com.billingpro.admin.data.local.dao.InvoiceDao
import com.billingpro.admin.data.local.dao.ProductDao
import com.billingpro.admin.data.local.dao.StockAdjustmentDao
import com.billingpro.admin.data.local.dao.UserDao
import com.billingpro.admin.data.local.entity.toDomain
import com.billingpro.admin.data.local.entity.toEntity
import com.billingpro.admin.data.remote.FirebaseRealtimeDataSource
import com.billingpro.admin.models.AdminAuthState
import com.billingpro.admin.models.AdminSession
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.AuditLog
import com.billingpro.admin.models.BackupPayload
import com.billingpro.admin.models.BestSellingProduct
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.DashboardMetrics
import com.billingpro.admin.models.GlobalSettings
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.ReportPeriod
import com.billingpro.admin.models.SalesChartPoint
import com.billingpro.admin.models.SalesReport
import com.billingpro.admin.models.StockAdjustment
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.models.StockReportSummary
import com.billingpro.admin.models.UserActivitySummary
import com.billingpro.admin.models.UserStatus
import com.billingpro.admin.utils.DateUtils
import com.billingpro.admin.utils.DeviceInfoProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val remote: FirebaseRealtimeDataSource,
    private val sessionManager: SecureSessionManager,
    private val deviceInfoProvider: DeviceInfoProvider
) : AuthRepository {

    private val authState = MutableStateFlow<AdminAuthState>(AdminAuthState.Checking)

    override fun observeAuthState(): Flow<AdminAuthState> = authState.asStateFlow()

    override suspend fun verifyCurrentAdminSession(): AdminAuthState {
        authState.value = AdminAuthState.Checking
        val deviceId = deviceInfoProvider.getDeviceIdHash()
        val deviceName = deviceInfoProvider.getDeviceDisplayName()
        val user = firebaseAuth.currentUser
        if (user == null) {
            sessionManager.clearSession()
            return AdminAuthState.ProvisioningRequired(deviceId, deviceName).also { authState.value = it }
        }
        return try {
            val tokenResult = user.getIdToken(true).await()
            val claims = tokenResult.claims ?: emptyMap()
            val isActiveAdmin = remote.isActiveAdmin(user.uid)
            val isDeviceAuthorized = remote.isAuthorizedDevice(user.uid, deviceId)
            when (val eval = AdminAuthGuard.evaluate(
                AdminAuthGuard.VerificationInput(user.uid, claims, isActiveAdmin, isDeviceAuthorized)
            )) {
                is AdminAuthGuard.VerificationResult.Authorized -> {
                    val session = AdminSession(user.uid, user.email.orEmpty(), deviceId, System.currentTimeMillis())
                    sessionManager.saveVerifiedSession(session)
                    AdminAuthState.Authorized(session)
                }
                is AdminAuthGuard.VerificationResult.Denied -> {
                    sessionManager.clearSession()
                    AdminAuthState.AccessDenied(eval.reason, deviceId, user.email)
                }
            }.also { authState.value = it }
        } catch (e: Exception) {
            sessionManager.clearSession()
            AdminAuthState.AccessDenied(e.localizedMessage ?: "Admin verification failed.", deviceId, user.email)
                .also { authState.value = it }
        }
    }

    override suspend fun provisionWithCustomToken(customToken: String): AdminAuthState {
        val deviceId = deviceInfoProvider.getDeviceIdHash()
        return try {
            authState.value = AdminAuthState.Checking
            firebaseAuth.signInWithCustomToken(customToken.trim()).await()
            verifyCurrentAdminSession()
        } catch (e: Exception) {
            AdminAuthState.AccessDenied(e.localizedMessage ?: "Provisioning token rejected.", deviceId)
                .also { authState.value = it }
        }
    }

    override suspend fun provisionWithAdminCredentials(email: String, password: String): AdminAuthState {
        val deviceId = deviceInfoProvider.getDeviceIdHash()
        return try {
            authState.value = AdminAuthState.Checking
            firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            verifyCurrentAdminSession()
        } catch (e: Exception) {
            AdminAuthState.AccessDenied(e.localizedMessage ?: "Admin credential sign-in failed.", deviceId, email)
                .also { authState.value = it }
        }
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
        sessionManager.clearSession()
        authState.value = AdminAuthState.ProvisioningRequired(
            deviceInfoProvider.getDeviceIdHash(),
            deviceInfoProvider.getDeviceDisplayName()
        )
    }

    override fun currentAdminUid(): String = firebaseAuth.currentUser?.uid.orEmpty()
    override fun currentAdminEmail(): String = firebaseAuth.currentUser?.email.orEmpty()
}

@Singleton
class AuditLogRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val auditLogDao: AuditLogDao,
    private val authRepository: AuthRepository
) : AuditLogRepository {

    override fun observeAuditLogs(): Flow<List<AuditLog>> =
        auditLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun recordAction(action: AuditAction, entityType: String, entityId: String, summary: String): AppResult<Unit> =
        runCatching {
            remote.appendAuditLog(
                AuditLog(
                    id = remote.generateKey(Paths.AUDIT_LOGS),
                    action = action,
                    entityType = entityType,
                    entityId = entityId,
                    summary = summary,
                    performedByUid = authRepository.currentAdminUid(),
                    performedByEmail = authRepository.currentAdminEmail(),
                    timestamp = System.currentTimeMillis()
                )
            )
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(it.localizedMessage ?: "Audit log error", it) }
        )
}

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val userDao: UserDao,
    private val auditLogRepository: AuditLogRepository
) : UserRepository {
    override fun observeUsers(): Flow<List<AppUser>> = userDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun updateUserStatus(user: AppUser, newStatus: UserStatus, reason: String): AppResult<Unit> =
        runCatching {
            remote.updateUserStatus(user.uid, newStatus, reason)
            val action = when (newStatus) {
                UserStatus.APPROVED -> if (user.status == UserStatus.BLOCKED || user.status == UserStatus.SUSPENDED) AuditAction.USER_UNBLOCKED else AuditAction.USER_APPROVED
                UserStatus.REJECTED -> AuditAction.USER_REJECTED
                UserStatus.BLOCKED -> AuditAction.USER_BLOCKED
                UserStatus.SUSPENDED -> AuditAction.USER_SUSPENDED
                UserStatus.PENDING -> AuditAction.USER_UNBLOCKED
            }
            auditLogRepository.recordAction(
                action, "user", user.uid,
                "Changed ${user.fullName.ifBlank { user.email }} from ${user.status} to $newStatus" +
                    if (reason.isNotBlank()) " (Reason: $reason)" else ""
            )
        }.fold(
            onSuccess = { AppResult.Success(Unit) },
            onFailure = { AppResult.Error(it.localizedMessage ?: "Failed to update user", it) }
        )
}

@Singleton
class CustomerRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val customerDao: CustomerDao,
    private val authRepository: AuthRepository,
    private val auditLogRepository: AuditLogRepository
) : CustomerRepository {
    override fun observeCustomers(): Flow<List<Customer>> = customerDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun saveCustomer(customer: Customer, isNew: Boolean): AppResult<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val prepared = customer.copy(
            id = customer.id.ifBlank { remote.generateKey(Paths.CUSTOMERS) },
            ownerUid = customer.ownerUid.ifBlank { authRepository.currentAdminUid() },
            createdAt = if (isNew || customer.createdAt == 0L) now else customer.createdAt,
            updatedAt = now
        )
        remote.saveCustomer(prepared)
        auditLogRepository.recordAction(
            if (isNew) AuditAction.CUSTOMER_CREATED else AuditAction.CUSTOMER_UPDATED,
            "customer", prepared.id, "${if (isNew) "Created" else "Updated"} customer ${prepared.name}"
        )
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to save customer", it) })

    override suspend fun deleteCustomer(customer: Customer): AppResult<Unit> = runCatching {
        remote.deleteCustomer(customer.id)
        auditLogRepository.recordAction(AuditAction.CUSTOMER_DELETED, "customer", customer.id, "Deleted customer ${customer.name}")
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to delete customer", it) })
}

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val productDao: ProductDao,
    private val stockAdjustmentDao: StockAdjustmentDao,
    private val authRepository: AuthRepository,
    private val auditLogRepository: AuditLogRepository
) : ProductRepository {
    override fun observeProducts(): Flow<List<Product>> = productDao.observeAll().map { it.map { e -> e.toDomain() } }
    override fun observeStockAdjustments(): Flow<List<StockAdjustment>> = stockAdjustmentDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun saveProduct(product: Product, isNew: Boolean): AppResult<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val prepared = product.copy(
            id = product.id.ifBlank { remote.generateKey(Paths.PRODUCTS) },
            ownerUid = product.ownerUid.ifBlank { authRepository.currentAdminUid() },
            createdAt = if (isNew || product.createdAt == 0L) now else product.createdAt,
            updatedAt = now
        )
        remote.saveProduct(prepared)
        auditLogRepository.recordAction(
            if (isNew) AuditAction.PRODUCT_CREATED else AuditAction.PRODUCT_UPDATED,
            "product", prepared.id, "${if (isNew) "Added" else "Updated"} product ${prepared.name} (SKU: ${prepared.sku})"
        )
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to save product", it) })

    override suspend fun deleteProduct(product: Product): AppResult<Unit> = runCatching {
        remote.deleteProduct(product.id)
        auditLogRepository.recordAction(AuditAction.PRODUCT_DELETED, "product", product.id, "Deleted product ${product.name}")
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to delete product", it) })

    override suspend fun adjustStock(product: Product, type: StockAdjustmentType, quantityDelta: Int, reason: String): AppResult<Unit> =
        runCatching {
            val newQty = product.quantity + quantityDelta
            require(newQty >= 0) { "Stock quantity cannot become negative." }
            val adj = StockAdjustment(
                id = remote.generateKey(Paths.STOCK_ADJUSTMENTS),
                productId = product.id,
                productName = product.name,
                sku = product.sku,
                type = type,
                quantityDelta = quantityDelta,
                previousQuantity = product.quantity,
                newQuantity = newQty,
                reason = reason,
                performedByUid = authRepository.currentAdminUid(),
                performedByEmail = authRepository.currentAdminEmail(),
                timestamp = System.currentTimeMillis()
            )
            remote.applyStockAdjustment(product, adj)
            auditLogRepository.recordAction(
                AuditAction.STOCK_ADJUSTED, "product", product.id,
                "Adjusted ${product.name} stock by $quantityDelta (${product.quantity} -> $newQty): $reason"
            )
        }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to adjust stock", it) })
}

@Singleton
class InvoiceRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val invoiceDao: InvoiceDao,
    private val auditLogRepository: AuditLogRepository
) : InvoiceRepository {
    override fun observeInvoices(): Flow<List<Invoice>> = invoiceDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun deleteInvoice(invoice: Invoice, reason: String): AppResult<Unit> = runCatching {
        remote.deleteInvoice(invoice.id)
        auditLogRepository.recordAction(
            AuditAction.INVOICE_DELETED, "invoice", invoice.id,
            "Deleted invoice #${invoice.invoiceNumber} (${invoice.customerName}, Total: ${invoice.grandTotal}). Reason: ${reason.ifBlank { "Admin deletion" }}"
        )
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to delete invoice", it) })
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val settingsDao: GlobalSettingsDao,
    private val authRepository: AuthRepository,
    private val auditLogRepository: AuditLogRepository
) : SettingsRepository {
    override fun observeGlobalSettings(): Flow<GlobalSettings> = settingsDao.observe().map { it?.toDomain() ?: GlobalSettings() }

    override suspend fun saveGlobalSettings(settings: GlobalSettings): AppResult<Unit> = runCatching {
        val updated = settings.copy(updatedAt = System.currentTimeMillis(), updatedByUid = authRepository.currentAdminUid())
        remote.saveGlobalSettings(updated)
        settingsDao.upsert(updated.toEntity())
        auditLogRepository.recordAction(
            AuditAction.SETTINGS_UPDATED, "global_settings", "global",
            "Updated global settings (${updated.businessName}, ${updated.currencyCode})"
        )
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Failed to save settings", it) })
}

@Singleton
class DashboardRepositoryImpl @Inject constructor(
    private val userRepository: UserRepository,
    private val customerRepository: CustomerRepository,
    private val productRepository: ProductRepository,
    private val invoiceRepository: InvoiceRepository
) : DashboardRepository {
    override fun observeDashboardMetrics(): Flow<DashboardMetrics> = combine(
        userRepository.observeUsers(),
        customerRepository.observeCustomers(),
        productRepository.observeProducts(),
        invoiceRepository.observeInvoices()
    ) { users, customers, products, invoices ->
        val lowStock = products.filter { it.isLowStock }
        val trend = invoices.groupBy { DateUtils.formatShortDay(it.createdAt) }
            .map { (label, list) -> SalesChartPoint(label, list.sumOf { it.grandTotal }, list.maxOfOrNull { it.createdAt } ?: 0L) }
            .sortedBy { it.timestamp }.takeLast(10)
        DashboardMetrics(
            totalUsers = users.size,
            pendingUsers = users.count { it.status == UserStatus.PENDING },
            approvedUsers = users.count { it.status == UserStatus.APPROVED },
            blockedUsers = users.count { it.status == UserStatus.BLOCKED || it.status == UserStatus.SUSPENDED },
            totalCustomers = customers.size,
            totalProducts = products.size,
            totalInvoices = invoices.size,
            totalSales = invoices.sumOf { it.grandTotal },
            totalDueAmount = invoices.sumOf { it.dueAmount },
            lowStockProductsCount = lowStock.size,
            lowStockProducts = lowStock.take(6),
            recentSalesTrend = trend
        )
    }
}

@Singleton
class ReportRepositoryImpl @Inject constructor(
    private val userRepository: UserRepository,
    private val productRepository: ProductRepository,
    private val invoiceRepository: InvoiceRepository,
    private val auditLogRepository: AuditLogRepository
) : ReportRepository {
    override fun observeSalesReport(period: ReportPeriod): Flow<SalesReport> = combine(
        userRepository.observeUsers(),
        productRepository.observeProducts(),
        invoiceRepository.observeInvoices(),
        auditLogRepository.observeAuditLogs()
    ) { users, products, invoices, logs ->
        val today = DateUtils.startOfToday()
        val week = DateUtils.startOfWeek()
        val month = DateUtils.startOfMonth()
        val year = DateUtils.startOfYear()
        val start = when (period) {
            ReportPeriod.DAILY -> today
            ReportPeriod.WEEKLY -> week
            ReportPeriod.MONTHLY -> month
            ReportPeriod.YEARLY -> year
            ReportPeriod.ALL_TIME -> 0L
        }
        val filtered = invoices.filter { it.createdAt >= start }
        val bestSellers = filtered.flatMap { it.items }
            .groupBy { it.productId.ifBlank { it.productName } }
            .values.map { grp ->
                val f = grp.first()
                BestSellingProduct(f.productId, f.productName, f.sku, grp.sumOf { it.quantity }, grp.sumOf { it.lineTotal })
            }.sortedByDescending { it.totalRevenue }.take(10)

        SalesReport(
            period = period,
            dailySales = invoices.filter { it.createdAt >= today }.sumOf { it.grandTotal },
            weeklySales = invoices.filter { it.createdAt >= week }.sumOf { it.grandTotal },
            monthlySales = invoices.filter { it.createdAt >= month }.sumOf { it.grandTotal },
            yearlySales = invoices.filter { it.createdAt >= year }.sumOf { it.grandTotal },
            totalRevenue = filtered.sumOf { it.grandTotal },
            totalOutstandingDues = filtered.sumOf { it.dueAmount },
            invoiceCountInPeriod = filtered.size,
            bestSellingProducts = bestSellers,
            stockSummary = StockReportSummary(
                totalProducts = products.size,
                totalUnitsInStock = products.sumOf { it.quantity },
                totalInventoryCostValue = products.sumOf { it.purchasePrice * it.quantity },
                totalInventoryRetailValue = products.sumOf { it.sellingPrice * it.quantity },
                lowStockCount = products.count { it.isLowStock },
                outOfStockCount = products.count { it.isOutOfStock }
            ),
            userActivity = UserActivitySummary(
                totalUsers = users.size,
                approvedUsers = users.count { it.status == UserStatus.APPROVED },
                pendingUsers = users.count { it.status == UserStatus.PENDING },
                blockedOrSuspendedUsers = users.count { it.status == UserStatus.BLOCKED || it.status == UserStatus.SUSPENDED },
                activeLast7Days = users.count { it.lastActiveAt >= System.currentTimeMillis() - 7L * 86_400_000L },
                totalAdminActionsInRange = logs.count { it.timestamp >= start }
            ),
            trendPoints = filtered.groupBy { DateUtils.formatShortDay(it.createdAt) }
                .map { (l, list) -> SalesChartPoint(l, list.sumOf { it.grandTotal }, list.maxOfOrNull { it.createdAt } ?: 0L) }
                .sortedBy { it.timestamp }
        )
    }
}

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val userDao: UserDao,
    private val customerDao: CustomerDao,
    private val productDao: ProductDao,
    private val stockAdjustmentDao: StockAdjustmentDao,
    private val invoiceDao: InvoiceDao,
    private val settingsDao: GlobalSettingsDao,
    private val authRepository: AuthRepository,
    private val auditLogRepository: AuditLogRepository
) : BackupRepository {
    override suspend fun buildBackupPayload(): AppResult<BackupPayload> = runCatching {
        val users = userDao.observeAll().first().associate { it.uid to it.toDomain() }
        val customers = customerDao.observeAll().first().associate { it.id to it.toDomain() }
        val products = productDao.observeAll().first().associate { it.id to it.toDomain() }
        val adjustments = stockAdjustmentDao.observeAll().first().associate { it.id to it.toDomain() }
        val invoices = invoiceDao.observeAll().first().associate { it.id to it.toDomain() }
        val settings = settingsDao.observe().first()?.toDomain() ?: GlobalSettings()
        val payload = BackupPayload(1, System.currentTimeMillis(), authRepository.currentAdminEmail(), "", users, customers, products, adjustments, invoices, settings)
        auditLogRepository.recordAction(AuditAction.BACKUP_CREATED, "backup", payload.createdAt.toString(), "Created backup snapshot")
        payload
    }.fold({ AppResult.Success(it) }, { AppResult.Error(it.localizedMessage ?: "Backup failed", it) })

    override suspend fun restoreBackupPayload(payload: BackupPayload): AppResult<Unit> = runCatching {
        val updates = hashMapOf<String, Any?>(
            Paths.USERS to payload.users.mapValues { (_, u) ->
                mapOf("uid" to u.uid, "fullName" to u.fullName, "email" to u.email, "phone" to u.phone, "businessName" to u.businessName, "role" to u.role, "status" to u.status.name, "statusReason" to u.statusReason, "registeredAt" to u.registeredAt, "updatedAt" to u.updatedAt, "lastActiveAt" to u.lastActiveAt, "devicePlatform" to u.devicePlatform)
            },
            Paths.CUSTOMERS to payload.customers.mapValues { (_, c) ->
                mapOf("id" to c.id, "ownerUid" to c.ownerUid, "name" to c.name, "phone" to c.phone, "email" to c.email, "address" to c.address, "gstNumber" to c.gstNumber, "totalPurchases" to c.totalPurchases, "totalPaid" to c.totalPaid, "outstandingDue" to c.outstandingDue, "createdAt" to c.createdAt, "updatedAt" to c.updatedAt)
            },
            Paths.PRODUCTS to payload.products.mapValues { (_, p) ->
                mapOf("id" to p.id, "ownerUid" to p.ownerUid, "name" to p.name, "sku" to p.sku, "category" to p.category, "unit" to p.unit, "purchasePrice" to p.purchasePrice, "sellingPrice" to p.sellingPrice, "quantity" to p.quantity, "lowStockThreshold" to p.lowStockThreshold, "isActive" to p.isActive, "createdAt" to p.createdAt, "updatedAt" to p.updatedAt)
            },
            Paths.STOCK_ADJUSTMENTS to payload.stockAdjustments.mapValues { (_, s) ->
                mapOf("id" to s.id, "productId" to s.productId, "productName" to s.productName, "sku" to s.sku, "type" to s.type.name, "quantityDelta" to s.quantityDelta, "previousQuantity" to s.previousQuantity, "newQuantity" to s.newQuantity, "reason" to s.reason, "performedByUid" to s.performedByUid, "performedByEmail" to s.performedByEmail, "timestamp" to s.timestamp)
            },
            Paths.INVOICES to payload.invoices.mapValues { (_, inv) ->
                mapOf(
                    "id" to inv.id, "invoiceNumber" to inv.invoiceNumber, "ownerUid" to inv.ownerUid, "customerId" to inv.customerId,
                    "customerName" to inv.customerName, "customerPhone" to inv.customerPhone, "customerAddress" to inv.customerAddress,
                    "items" to inv.items.map { mapOf("productId" to it.productId, "productName" to it.productName, "sku" to it.sku, "quantity" to it.quantity, "unitPrice" to it.unitPrice, "lineTotal" to it.lineTotal) },
                    "subtotal" to inv.subtotal, "discountAmount" to inv.discountAmount, "taxAmount" to inv.taxAmount,
                    "grandTotal" to inv.grandTotal, "paidAmount" to inv.paidAmount, "dueAmount" to inv.dueAmount,
                    "paymentStatus" to inv.paymentStatus.name,
                    "payments" to inv.payments.associate { pay -> pay.id.ifBlank { pay.paidAt.toString() } to mapOf("id" to pay.id, "amount" to pay.amount, "method" to pay.method, "reference" to pay.reference, "paidAt" to pay.paidAt) },
                    "notes" to inv.notes, "createdAt" to inv.createdAt, "dueDate" to inv.dueDate
                )
            },
            Paths.GLOBAL_SETTINGS to mapOf(
                "whatsappNumber" to payload.globalSettings.whatsappNumber, "callNumber" to payload.globalSettings.callNumber,
                "businessName" to payload.globalSettings.businessName, "businessAddress" to payload.globalSettings.businessAddress,
                "businessLogoUrl" to payload.globalSettings.businessLogoUrl, "currencyCode" to payload.globalSettings.currencyCode,
                "currencySymbol" to payload.globalSettings.currencySymbol, "defaultTaxPercent" to payload.globalSettings.defaultTaxPercent,
                "invoicePrefix" to payload.globalSettings.invoicePrefix, "updatedAt" to System.currentTimeMillis(), "updatedByUid" to authRepository.currentAdminUid()
            )
        )
        remote.restoreNodes(updates)
        auditLogRepository.recordAction(AuditAction.BACKUP_RESTORED, "backup", payload.createdAt.toString(), "Restored backup from ${DateUtils.formatDateTime(payload.createdAt)}")
    }.fold({ AppResult.Success(Unit) }, { AppResult.Error(it.localizedMessage ?: "Restore failed", it) })
}
