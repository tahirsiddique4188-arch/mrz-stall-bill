package com.billingpro.admin

import com.billingpro.admin.domain.validator.InputValidators
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorsTest {

    @Test
    fun `validates product inputs properly`() {
        assertTrue(InputValidators.validateProduct("Scanner", "SCN-01", "1200", "1800", "10", "3").isValid)
        assertFalse(InputValidators.validateProduct("", "SCN-01", "1200", "1800", "10", "3").isValid)
        assertFalse(InputValidators.validateProduct("Scanner", "SCN-01", "-10", "1800", "10", "3").isValid)
        assertFalse(InputValidators.validateProduct("Scanner", "SCN-01", "1200", "1800", "-1", "3").isValid)
    }

    @Test
    fun `validates customer and global settings`() {
        assertTrue(InputValidators.validateCustomer("Priya Das", "+919876543210", "priya@example.com").isValid)
        assertFalse(InputValidators.validateCustomer("Priya Das", "123", "priya@example.com").isValid)
        assertTrue(InputValidators.validateGlobalSettings("Billing Pro Corp", "+919876543210", "+919876543210", "INR", "₹").isValid)
        assertFalse(InputValidators.validateGlobalSettings("", "+919876543210", "+919876543210", "INR", "₹").isValid)
    }

    @Test
    fun `validates stock adjustment boundaries`() {
        assertTrue(InputValidators.validateStockAdjustment(10, -5, "Sold offline").isValid)
        assertFalse(InputValidators.validateStockAdjustment(10, -11, "Over-deduction").isValid)
        assertFalse(InputValidators.validateStockAdjustment(10, 0, "Zero").isValid)
        assertFalse(InputValidators.validateStockAdjustment(10, 5, "").isValid)
    }
}
