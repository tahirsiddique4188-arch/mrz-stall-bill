package com.billingpro.admin.core.security

/**
 * Pure domain verification logic for trusted server-side Firebase Admin claims
 * and RTDB admin registry checks. Never trusts client-side flags.
 */
object AdminAuthGuard {

    data class VerificationInput(
        val uid: String?,
        val claims: Map<String, Any?>,
        val isActiveInAdminRegistry: Boolean,
        val isDeviceAuthorized: Boolean
    )

    sealed class VerificationResult {
        data class Authorized(val uid: String, val role: String) : VerificationResult()
        data class Denied(val reason: String) : VerificationResult()
    }

    fun evaluate(input: VerificationInput): VerificationResult {
        if (input.uid.isNullOrBlank()) {
            return VerificationResult.Denied("No authenticated Firebase Admin session found.")
        }

        val hasAdminClaim = input.claims["admin"] == true
        val roleClaim = (input.claims["role"] as? String)?.lowercase()
        val hasAdminRole = roleClaim == "admin" || roleClaim == "super_admin"

        if (!hasAdminClaim || !hasAdminRole) {
            return VerificationResult.Denied(
                "Missing verified server-side Admin custom claims (admin=true, role=admin). " +
                    "Provision this account via the Firebase Admin SDK script."
            )
        }

        if (!input.isActiveInAdminRegistry) {
            return VerificationResult.Denied(
                "Account is not active in the /admins registry or has been revoked."
            )
        }

        if (!input.isDeviceAuthorized) {
            return VerificationResult.Denied(
                "This Android device is not authorized for Admin access. " +
                    "Bind this Device ID via the server-side provisioning script."
            )
        }

        return VerificationResult.Authorized(
            uid = input.uid,
            role = roleClaim ?: "admin"
        )
    }
}
