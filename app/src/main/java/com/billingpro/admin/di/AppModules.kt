package com.billingpro.admin.di

import android.content.Context
import androidx.room.Room
import com.billingpro.admin.core.config.FirebaseConfig
import com.billingpro.admin.data.local.BillingProDatabase
import com.billingpro.admin.data.local.dao.AuditLogDao
import com.billingpro.admin.data.local.dao.CustomerDao
import com.billingpro.admin.data.local.dao.GlobalSettingsDao
import com.billingpro.admin.data.local.dao.InvoiceDao
import com.billingpro.admin.data.local.dao.ProductDao
import com.billingpro.admin.data.local.dao.StockAdjustmentDao
import com.billingpro.admin.data.local.dao.UserDao
import com.billingpro.admin.repositories.AuditLogRepository
import com.billingpro.admin.repositories.AuditLogRepositoryImpl
import com.billingpro.admin.repositories.AuthRepository
import com.billingpro.admin.repositories.AuthRepositoryImpl
import com.billingpro.admin.repositories.BackupRepository
import com.billingpro.admin.repositories.BackupRepositoryImpl
import com.billingpro.admin.repositories.CustomerRepository
import com.billingpro.admin.repositories.CustomerRepositoryImpl
import com.billingpro.admin.repositories.DashboardRepository
import com.billingpro.admin.repositories.DashboardRepositoryImpl
import com.billingpro.admin.repositories.InvoiceRepository
import com.billingpro.admin.repositories.InvoiceRepositoryImpl
import com.billingpro.admin.repositories.ProductRepository
import com.billingpro.admin.repositories.ProductRepositoryImpl
import com.billingpro.admin.repositories.ReportRepository
import com.billingpro.admin.repositories.ReportRepositoryImpl
import com.billingpro.admin.repositories.SettingsRepository
import com.billingpro.admin.repositories.SettingsRepositoryImpl
import com.billingpro.admin.repositories.UserRepository
import com.billingpro.admin.repositories.UserRepositoryImpl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    @Provides @Singleton fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()
    @Provides @Singleton fun provideFirebaseDatabase(): FirebaseDatabase =
        FirebaseDatabase.getInstance(FirebaseConfig.DATABASE_URL).apply { runCatching { setPersistenceEnabled(true) } }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BillingProDatabase =
        Room.databaseBuilder(context, BillingProDatabase::class.java, "billing_pro_admin_cache.db")
            .fallbackToDestructiveMigration().build()

    @Provides fun provideUserDao(db: BillingProDatabase): UserDao = db.userDao()
    @Provides fun provideCustomerDao(db: BillingProDatabase): CustomerDao = db.customerDao()
    @Provides fun provideProductDao(db: BillingProDatabase): ProductDao = db.productDao()
    @Provides fun provideStockAdjustmentDao(db: BillingProDatabase): StockAdjustmentDao = db.stockAdjustmentDao()
    @Provides fun provideInvoiceDao(db: BillingProDatabase): InvoiceDao = db.invoiceDao()
    @Provides fun provideGlobalSettingsDao(db: BillingProDatabase): GlobalSettingsDao = db.globalSettingsDao()
    @Provides fun provideAuditLogDao(db: BillingProDatabase): AuditLogDao = db.auditLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindAuditLogRepository(impl: AuditLogRepositoryImpl): AuditLogRepository
    @Binds @Singleton abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
    @Binds @Singleton abstract fun bindCustomerRepository(impl: CustomerRepositoryImpl): CustomerRepository
    @Binds @Singleton abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository
    @Binds @Singleton abstract fun bindInvoiceRepository(impl: InvoiceRepositoryImpl): InvoiceRepository
    @Binds @Singleton abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds @Singleton abstract fun bindDashboardRepository(impl: DashboardRepositoryImpl): DashboardRepository
    @Binds @Singleton abstract fun bindReportRepository(impl: ReportRepositoryImpl): ReportRepository
    @Binds @Singleton abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
