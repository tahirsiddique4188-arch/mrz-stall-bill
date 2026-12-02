package com.billingpro.admin

import com.billingpro.admin.core.security.AdminAuthGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAuthGuardTest {

    @Test
    fun `denies access when uid is null or blank`() {
        val result = AdminAuthGuard.evaluate(
            AdminAuthGuard.VerificationInput(
                uid = null,
                claims = mapOf("admin" to true, "role" to "admin"),
                isActiveInAdminRegistry = true,
                isDeviceAuthorized = true
            )
        )
        assertTrue(result is AdminAuthGuard.VerificationResult.Denied)
    }

    @Test
    fun `denies access when admin custom claim is missing or false`() {
        val result = AdminAuthGuard.evaluate(
            AdminAuthGuard.VerificationInput(
                uid = "user-123",
                claims = mapOf("admin" to false, "role" to "user"),
                isActiveInAdminRegistry = true,
                isDeviceAuthorized = true
            )
        )
        assertTrue(result is AdminAuthGuard.VerificationResult.Denied)
    }

    @Test
    fun `denies access when admin registry entry is inactive`() {
        val result = AdminAuthGuard.evaluate(
            AdminAuthGuard.VerificationInput(
                uid = "admin-1",
                claims = mapOf("admin" to true, "role" to "admin"),
                isActiveInAdminRegistry = false,
                isDeviceAuthorized = true
            )
        )
        assertTrue(result is AdminAuthGuard.VerificationResult.Denied)
    }

    @Test
    fun `denies access when device is not authorized`() {
        val result = AdminAuthGuard.evaluate(
            AdminAuthGuard.VerificationInput(
                uid = "admin-1",
                claims = mapOf("admin" to true, "role" to "admin"),
                isActiveInAdminRegistry = true,
                isDeviceAuthorized = false
            )
        )
        assertTrue(result is AdminAuthGuard.VerificationResult.Denied)
    }

    @Test
    fun `authorizes valid admin with claims registry and device binding`() {
        val result = AdminAuthGuard.evaluate(
            AdminAuthGuard.VerificationInput(
                uid = "admin-1",
                claims = mapOf("admin" to true, "role" to "admin"),
                isActiveInAdminRegistry = true,
                isDeviceAuthorized = true
            )
        )
        assertTrue(result is AdminAuthGuard.VerificationResult.Authorized)
        assertEquals("admin-1", (result as AdminAuthGuard.VerificationResult.Authorized).uid)
    }
}
