package com.billingpro.admin.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.billingpro.admin.data.local.dao.AuditLogDao
import com.billingpro.admin.data.local.dao.CustomerDao
import com.billingpro.admin.data.local.dao.GlobalSettingsDao
import com.billingpro.admin.data.local.dao.InvoiceDao
import com.billingpro.admin.data.local.dao.ProductDao
import com.billingpro.admin.data.local.dao.StockAdjustmentDao
import com.billingpro.admin.data.local.dao.UserDao
import com.billingpro.admin.data.local.entity.AuditLogEntity
import com.billingpro.admin.data.local.entity.CustomerEntity
import com.billingpro.admin.data.local.entity.GlobalSettingsEntity
import com.billingpro.admin.data.local.entity.InvoiceEntity
import com.billingpro.admin.data.local.entity.ProductEntity
import com.billingpro.admin.data.local.entity.StockAdjustmentEntity
import com.billingpro.admin.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class, CustomerEntity::class, ProductEntity::class,
        StockAdjustmentEntity::class, InvoiceEntity::class,
        GlobalSettingsEntity::class, AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BillingProDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun customerDao(): CustomerDao
    abstract fun productDao(): ProductDao
    abstract fun stockAdjustmentDao(): StockAdjustmentDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun globalSettingsDao(): GlobalSettingsDao
    abstract fun auditLogDao(): AuditLogDao
}
