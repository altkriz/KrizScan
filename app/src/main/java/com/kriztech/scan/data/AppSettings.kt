package com.kriztech.scan.data

import android.content.Context

data class AppSettings(
    val defaultFilter: String = "magic",
    val format: String = "pdf",
    val theme: String = "light",
    val inboxEnabled: Boolean = false,
    val inboxUri: String = "",
    val accessibilityEnabled: Boolean = false,
    val autoEnhance: Boolean = true,
    val jpegQuality: Int = 100,
    val jpegColor: Boolean = true,
    val pageFormat: String = "FIT_TO_IMAGE",
    val pdfQuality: String = "HIGH",
    val autoCapture: Boolean = true,
    val captureDpi: Int = 300
) {
    fun save(context: Context) {
        context.getSharedPreferences("krizscan", Context.MODE_PRIVATE).edit()
            .putString("defaultFilter", defaultFilter)
            .putString("format", format)
            .putString("theme", theme)
            .putBoolean("inboxEnabled", inboxEnabled)
            .putString("inboxUri", inboxUri)
            .putBoolean("accessibilityEnabled", accessibilityEnabled)
            .putBoolean("autoEnhance", autoEnhance)
            .putInt("jpegQuality", jpegQuality)
            .putBoolean("jpegColor", jpegColor)
            .putString("pageFormat", pageFormat)
            .putString("pdfQuality", pdfQuality)
            .putBoolean("autoCapture", autoCapture)
            .putInt("captureDpi", captureDpi)
            .apply()
    }

    companion object {
        fun load(context: Context): AppSettings {
            val p = context.getSharedPreferences("krizscan", Context.MODE_PRIVATE)
            return AppSettings(
                defaultFilter = p.getString("defaultFilter", "magic") ?: "magic",
                format = p.getString("format", "pdf") ?: "pdf",
                theme = p.getString("theme", "light") ?: "light",
                inboxEnabled = p.getBoolean("inboxEnabled", false),
                inboxUri = p.getString("inboxUri", "") ?: "",
                accessibilityEnabled = p.getBoolean("accessibilityEnabled", false),
                autoEnhance = p.getBoolean("autoEnhance", true),
                jpegQuality = p.getInt("jpegQuality", 100),
                jpegColor = p.getBoolean("jpegColor", true),
                pageFormat = p.getString("pageFormat", "FIT_TO_IMAGE") ?: "FIT_TO_IMAGE",
                pdfQuality = p.getString("pdfQuality", "HIGH") ?: "HIGH",
                autoCapture = p.getBoolean("autoCapture", true),
                captureDpi = p.getInt("captureDpi", 300)
            )
        }
    }
}
