package com.billingpro.admin.domain.validator

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object InputValidators {

    fun validateProduct(
        name: String,
        sku: String,
        purchasePrice: String,
        sellingPrice: String,
        quantity: String,
        lowStockThreshold: String
    ): ValidationResult {
        if (name.isBlank()) return ValidationResult(false, "Product name is required.")
        if (sku.isBlank()) return ValidationResult(false, "Product SKU is required.")
        val purchase = purchasePrice.toDoubleOrNull()
            ?: return ValidationResult(false, "Enter a valid purchase price.")
        if (purchase < 0.0) return ValidationResult(false, "Purchase price cannot be negative.")
        val selling = sellingPrice.toDoubleOrNull()
            ?: return ValidationResult(false, "Enter a valid selling price.")
        if (selling < 0.0) return ValidationResult(false, "Selling price cannot be negative.")
        val qty = quantity.toIntOrNull()
            ?: return ValidationResult(false, "Enter a valid integer quantity.")
        if (qty < 0) return ValidationResult(false, "Quantity cannot be negative.")
        val threshold = lowStockThreshold.toIntOrNull()
            ?: return ValidationResult(false, "Enter a valid low-stock threshold.")
        if (threshold < 0) return ValidationResult(false, "Low-stock threshold cannot be negative.")
        return ValidationResult(true)
    }

    fun validateCustomer(
        name: String,
        phone: String,
        email: String
    ): ValidationResult {
        if (name.isBlank()) return ValidationResult(false, "Customer name is required.")
        if (phone.isBlank() || phone.filter { it.isDigit() }.length < 7) {
            return ValidationResult(false, "Enter a valid phone number (at least 7 digits).")
        }
        if (email.isNotBlank() && !email.contains("@")) {
            return ValidationResult(false, "Enter a valid email address or leave it blank.")
        }
        return ValidationResult(true)
    }

    fun validateGlobalSettings(
        businessName: String,
        whatsappNumber: String,
        callNumber: String,
        currencyCode: String,
        currencySymbol: String
    ): ValidationResult {
        if (businessName.isBlank()) return ValidationResult(false, "Business name is required.")
        if (whatsappNumber.isNotBlank() && whatsappNumber.filter { it.isDigit() }.length < 7) {
            return ValidationResult(false, "Enter a valid WhatsApp number with country code.")
        }
        if (callNumber.isNotBlank() && callNumber.filter { it.isDigit() }.length < 7) {
            return ValidationResult(false, "Enter a valid call contact number.")
        }
        if (currencyCode.isBlank() || currencySymbol.isBlank()) {
            return ValidationResult(false, "Currency code and symbol are required.")
        }
        return ValidationResult(true)
    }

    fun validateStockAdjustment(
        currentQty: Int,
        delta: Int,
        reason: String
    ): ValidationResult {
        if (delta == 0) return ValidationResult(false, "Adjustment quantity must be non-zero.")
        if (currentQty + delta < 0) return ValidationResult(false, "Resulting stock quantity cannot be negative.")
        if (reason.isBlank()) return ValidationResult(false, "Provide a reason for the stock adjustment.")
        return ValidationResult(true)
    }
}
