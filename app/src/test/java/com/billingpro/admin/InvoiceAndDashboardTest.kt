package com.billingpro.admin

import com.billingpro.admin.core.result.AppResult
import com.billingpro.admin.data.local.dao.InvoiceDao
import com.billingpro.admin.data.remote.FirebaseRealtimeDataSource
import com.billingpro.admin.models.AppUser
import com.billingpro.admin.models.AuditAction
import com.billingpro.admin.models.Customer
import com.billingpro.admin.models.Invoice
import com.billingpro.admin.models.Product
import com.billingpro.admin.models.UserStatus
import com.billingpro.admin.repositories.AuditLogRepository
import com.billingpro.admin.repositories.CustomerRepository
import com.billingpro.admin.repositories.DashboardRepositoryImpl
import com.billingpro.admin.repositories.InvoiceRepository
import com.billingpro.admin.repositories.InvoiceRepositoryImpl
import com.billingpro.admin.repositories.ProductRepository
import com.billingpro.admin.repositories.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvoiceAndDashboardTest {

    @Test
    fun `deleting invoice records immutable audit log`() = runTest {
        val remote = mockk<FirebaseRealtimeDataSource>(relaxed = true)
        val dao = mockk<InvoiceDao>(relaxed = true)
        val audit = mockk<AuditLogRepository>()
        coEvery { audit.recordAction(any(), any(), any(), any()) } returns AppResult.Success(Unit)

        val repo = InvoiceRepositoryImpl(remote, dao, audit)
        val invoice = Invoice(id = "inv-1", invoiceNumber = "INV-1001", customerName = "Metro Mart", grandTotal = 4500.0)

        val result = repo.deleteInvoice(invoice, "Duplicate entry")
        assertTrue(result is AppResult.Success)
        coVerify { remote.deleteInvoice("inv-1") }
        coVerify { audit.recordAction(AuditAction.INVOICE_DELETED, "invoice", "inv-1", any()) }
    }

    @Test
    fun `dashboard aggregates all 10 metrics accurately`() = runTest {
        val userRepo = mockk<UserRepository>()
        val custRepo = mockk<CustomerRepository>()
        val prodRepo = mockk<ProductRepository>()
        val invRepo = mockk<InvoiceRepository>()

        every { userRepo.observeUsers() } returns flowOf(
            listOf(
                AppUser(uid = "1", status = UserStatus.APPROVED),
                AppUser(uid = "2", status = UserStatus.PENDING),
                AppUser(uid = "3", status = UserStatus.BLOCKED)
            )
        )
        every { custRepo.observeCustomers() } returns flowOf(listOf(Customer(id = "c1"), Customer(id = "c2")))
        every { prodRepo.observeProducts() } returns flowOf(
            listOf(
                Product(id = "p1", quantity = 2, lowStockThreshold = 5),
                Product(id = "p2", quantity = 25, lowStockThreshold = 5)
            )
        )
        every { invRepo.observeInvoices() } returns flowOf(
            listOf(
                Invoice(id = "i1", grandTotal = 1000.0, dueAmount = 200.0, createdAt = 1_700_000_000_000L),
                Invoice(id = "i2", grandTotal = 2500.0, dueAmount = 0.0, createdAt = 1_700_086_400_000L)
            )
        )

        val dashRepo = DashboardRepositoryImpl(userRepo, custRepo, prodRepo, invRepo)
        val metrics = dashRepo.observeDashboardMetrics().first()

        assertEquals(3, metrics.totalUsers)
        assertEquals(1, metrics.pendingUsers)
        assertEquals(1, metrics.approvedUsers)
        assertEquals(1, metrics.blockedUsers)
        assertEquals(2, metrics.totalCustomers)
        assertEquals(2, metrics.totalProducts)
        assertEquals(2, metrics.totalInvoices)
        assertEquals(3500.0, metrics.totalSales, 0.01)
        assertEquals(200.0, metrics.totalDueAmount, 0.01)
        assertEquals(1, metrics.lowStockProductsCount)
    }
}
