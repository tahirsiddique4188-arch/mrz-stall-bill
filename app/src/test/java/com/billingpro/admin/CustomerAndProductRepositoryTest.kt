package com.billingpro.admin

import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.data.local.dao.CustomerDao
import com.billingpro.admin.data.local.dao.ProductDao
import com.billingpro.admin.data.local.dao.StockAdjustmentDao
import com.billingpro.admin.data.remote.FirebaseRealtimeDataSource
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.StockAdjustmentType
import com.billingpro.admin.repositories.AuditLogRepository
import com.billingpro.admin.repositories.AuthRepository
import com.billingpro.admin.repositories.CustomerRepositoryImpl
import com.billingpro.admin.repositories.ProductRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerAndProductRepositoryTest {

    @Test
    fun `saving and deleting customer writes audit logs`() = runTest {
        val remote = mockk<FirebaseRealtimeDataSource>(relaxed = true)
        val dao = mockk<CustomerDao>(relaxed = true)
        val auth = mockk<AuthRepository>()
        val audit = mockk<AuditLogRepository>()
        every { remote.generateKey(any()) } returns "cust-1"
        every { auth.currentAdminUid() } returns "admin-1"
        coEvery { audit.recordAction(any(), any(), any(), any()) } returns AppResult.Success(Unit)

        val repo = CustomerRepositoryImpl(remote, dao, auth, audit)
        val customer = Customer(id = "cust-1", name = "Acme Traders", phone = "+919876543210")

        val saveRes = repo.saveCustomer(customer, isNew = true)
        assertTrue(saveRes is AppResult.Success)
        coVerify { audit.recordAction(AuditAction.CUSTOMER_CREATED, "customer", "cust-1", any()) }

        val delRes = repo.deleteCustomer(customer)
        assertTrue(delRes is AppResult.Success)
        coVerify { audit.recordAction(AuditAction.CUSTOMER_DELETED, "customer", "cust-1", any()) }
    }

    @Test
    fun `product stock adjustment prevents negative quantity and logs valid adjustment`() = runTest {
        val remote = mockk<FirebaseRealtimeDataSource>(relaxed = true)
        val productDao = mockk<ProductDao>(relaxed = true)
        val adjDao = mockk<StockAdjustmentDao>(relaxed = true)
        val auth = mockk<AuthRepository>()
        val audit = mockk<AuditLogRepository>()
        every { remote.generateKey(any()) } returns "adj-1"
        every { auth.currentAdminUid() } returns "admin-1"
        every { auth.currentAdminEmail() } returns "admin@billingpro.com"
        coEvery { audit.recordAction(any(), any(), any(), any()) } returns AppResult.Success(Unit)

        val repo = ProductRepositoryImpl(remote, productDao, adjDao, auth, audit)
        val product = Product(id = "p-1", name = "Thermal Paper Roll", sku = "TPR-80", quantity = 10)

        val invalidRes = repo.adjustStock(product, StockAdjustmentType.STOCK_OUT, -15, "Damaged")
        assertTrue(invalidRes is AppResult.Error)

        val validRes = repo.adjustStock(product, StockAdjustmentType.STOCK_IN, 20, "Restock")
        assertTrue(validRes is AppResult.Success)
        coVerify { remote.applyStockAdjustment(product, match { it.newQuantity == 30 }) }
        coVerify { audit.recordAction(AuditAction.STOCK_ADJUSTED, "product", "p-1", any()) }
    }
}
