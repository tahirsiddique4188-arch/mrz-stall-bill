package com.billingpro.admin.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.billingpro.admin.data.local.entity.AuditLogEntity
import com.billingpro.admin.data.local.entity.CustomerEntity
import com.billingpro.admin.data.local.entity.GlobalSettingsEntity
import com.billingpro.admin.data.local.entity.InvoiceEntity
import com.billingpro.admin.data.local.entity.ProductEntity
import com.billingpro.admin.data.local.entity.StockAdjustmentEntity
import com.billingpro.admin.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users_cache ORDER BY registeredAt DESC")
    fun observeAll(): Flow<List<UserEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserEntity>)
    @Query("DELETE FROM users_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(users: List<UserEntity>) { clearAll(); insertAll(users) }
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers_cache ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomerEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)
    @Query("DELETE FROM customers_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(customers: List<CustomerEntity>) { clearAll(); insertAll(customers) }
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products_cache ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)
    @Query("DELETE FROM products_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(products: List<ProductEntity>) { clearAll(); insertAll(products) }
}

@Dao
interface StockAdjustmentDao {
    @Query("SELECT * FROM stock_adjustments_cache ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<StockAdjustmentEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StockAdjustmentEntity>)
    @Query("DELETE FROM stock_adjustments_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(items: List<StockAdjustmentEntity>) { clearAll(); insertAll(items) }
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices_cache ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(invoices: List<InvoiceEntity>)
    @Query("DELETE FROM invoices_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(invoices: List<InvoiceEntity>) { clearAll(); insertAll(invoices) }
}

@Dao
interface GlobalSettingsDao {
    @Query("SELECT * FROM global_settings_cache WHERE id = 1")
    fun observe(): Flow<GlobalSettingsEntity?>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: GlobalSettingsEntity)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs_cache ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<AuditLogEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<AuditLogEntity>)
    @Query("DELETE FROM audit_logs_cache")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(logs: List<AuditLogEntity>) { clearAll(); insertAll(logs) }
}
