package com.billingpro.admin.core.config

object FirebaseConfig {
    const val API_KEY = "AIzaSyAHurBJNU3fjRJAjoQqyYupccoCWEfCkqU"
    const val AUTH_DOMAIN = "secret-chat-abcd8.firebaseapp.com"
    const val DATABASE_URL = "https://secret-chat-abcd8-default-rtdb.firebaseio.com"
    const val PROJECT_ID = "secret-chat-abcd8"
    const val STORAGE_BUCKET = "secret-chat-abcd8.firebasestorage.app"
    const val MESSAGING_SENDER_ID = "1075411007724"
    const val APP_ID = "1:1075411007724:web:bf2f07ce080137b057cdc9"

    // Shared Realtime Database Paths (identical across Admin & User Android/Windows apps)
    object Paths {
        const val ADMINS = "admins"
        const val ADMIN_DEVICES = "admin_devices"
        const val USERS = "users"
        const val CUSTOMERS = "customers"
        const val PRODUCTS = "products"
        const val STOCK_ADJUSTMENTS = "stock_adjustments"
        const val INVOICES = "invoices"
        const val GLOBAL_SETTINGS = "global_settings"
        const val AUDIT_LOGS = "audit_logs"
        const val BACKUP_METADATA = "backup_metadata"
    }
}
