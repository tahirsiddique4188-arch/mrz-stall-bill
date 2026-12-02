package com.billingpro.admin.services

import com.billingpro.admin.data.local.dao.AuditLogDao
import com.billingpro.admin.data.local.dao.CustomerDao
import com.billingpro.admin.data.local.dao.GlobalSettingsDao
import com.billingpro.admin.data.local.dao.InvoiceDao
import com.billingpro.admin.data.local.dao.ProductDao
import com.billingpro.admin.data.local.dao.StockAdjustmentDao
import com.billingpro.admin.data.local.dao.UserDao
import com.billingpro.admin.data.local.entity.toEntity
import com.billingpro.admin.data.remote.FirebaseRealtimeDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseSyncService @Inject constructor(
    private val remote: FirebaseRealtimeDataSource,
    private val userDao: UserDao,
    private val customerDao: CustomerDao,
    private val productDao: ProductDao,
    private val stockAdjustmentDao: StockAdjustmentDao,
    private val invoiceDao: InvoiceDao,
    private val settingsDao: GlobalSettingsDao,
    private val auditLogDao: AuditLogDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    fun startSync() {
        if (syncJob?.isActive == true) return
        syncJob = scope.launch {
            launch { remote.observeUsers().catch { }.collect { userDao.replaceAll(it.map { e -> e.toEntity() }) } }
            launch { remote.observeCustomers().catch { }.collect { customerDao.replaceAll(it.map { e -> e.toEntity() }) } }
            launch { remote.observeProducts().catch { }.collect { productDao.replaceAll(it.map { e -> e.toEntity() }) } }
            launch { remote.observeStockAdjustments().catch { }.collect { stockAdjustmentDao.replaceAll(it.map { e -> e.toEntity() }) } }
            launch { remote.observeInvoices().catch { }.collect { invoiceDao.replaceAll(it.map { e -> e.toEntity() }) } }
            launch { remote.observeGlobalSettings().catch { }.collect { settingsDao.upsert(it.toEntity()) } }
            launch { remote.observeAuditLogs().catch { }.collect { auditLogDao.replaceAll(it.map { e -> e.toEntity() }) } }
        }
    }

    fun stopSync() {
        syncJob?.cancel()
        syncJob = null
    }
}
