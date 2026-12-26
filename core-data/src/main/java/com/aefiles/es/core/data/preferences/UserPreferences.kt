package com.aefiles.es.core.data.preferences

enum class AppThemeMode(val title: String, val subtitle: String) {
    SYSTEM("System Default", "Follow Android OS appearance"),
    DARK("Deep Navy Dark", "Sleek dark glass aesthetic"),
    LIGHT("Crystal Ice Light", "High clarity daytime look"),
    AMOLED("OLED Pure Black", "True #000000 black for OLED savings")
}

enum class AppAccentColor(val title: String, val hexCode: Long, val gradientEnd: Long) {
    NEURAL_CYAN("Neural Cyan", 0xFF00E5FF, 0xFF00FFA3),
    ELECTRIC_GREEN("Electric Green", 0xFF00FFA3, 0xFF10B981),
    AETHER_VIOLET("Aether Violet", 0xFF8B5CF6, 0xFF6366F1),
    SUNSET_AMBER("Sunset Amber", 0xFFF97316, 0xFFEAB308),
    CRIMSON_ROSE("Cyber Rose", 0xFFEC4899, 0xFFF43F5E)
}

enum class FileSizeStandard(val title: String, val description: String) {
    BINARY_1024("Binary (1024 B)", "1 KB = 1024 Bytes (Standard OS)"),
    DECIMAL_1000("Decimal (1000 B)", "1 KB = 1000 Bytes (Storage Drive Standard)")
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.NEURAL_CYAN,
    val glassBlurEnabled: Boolean = true,
    val showHiddenFiles: Boolean = false,
    val fileSizeStandard: FileSizeStandard = FileSizeStandard.BINARY_1024,
    val defaultStartFolder: String = "/storage/emulated/0",
    val defaultViewMode: String = "LIST",
    val defaultSortOrder: String = "DATE_DESC",
    val ftpPort: Int = 2121,
    val ftpAnonymousAllowed: Boolean = true,
    val autoStopFtpOnLowBattery: Boolean = true
)
