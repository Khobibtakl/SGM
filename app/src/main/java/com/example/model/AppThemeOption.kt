package com.example.model

import androidx.compose.ui.graphics.Color

enum class AppThemeOption(
    val title: String,
    val titlePs: String,
    val titleFa: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val surfaceGradientStart: Color,
    val surfaceGradientEnd: Color
) {
    BENTO_ELECTRIC_BLUE(
        "Bento Electric Blue",
        "بینټو نیلي",
        "بینتو آبی",
        Color(0xFF2563EB),
        Color(0xFF1D4ED8),
        Color(0xFF60A5FA),
        Color(0xFF050B18),
        Color(0xFF0C1427)
    ),
    SPIN_GHAR_EMERALD(
        "Spin Ghar Emerald",
        "سپین غر زمرد",
        "زمرد سپین غر",
        Color(0xFF00B074),
        Color(0xFF008955),
        Color(0xFFD4AF37),
        Color(0xFF081B15),
        Color(0xFF0F3227)
    ),
    AFGHAN_LAPIS(
        "Afghan Lapis Ocean",
        "د افغانستان لاجورد",
        "لاجورد افغان",
        Color(0xFF1E88E5),
        Color(0xFF0D47A1),
        Color(0xFF00E5FF),
        Color(0xFF0A192F),
        Color(0xFF112240)
    ),
    SUNSET_GOLD(
        "Sunset Amber Gold",
        "زرین ماښام",
        "غروب زرین",
        Color(0xFFFFB300),
        Color(0xFFFF8F00),
        Color(0xFFFF6F00),
        Color(0xFF2A1C0A),
        Color(0xFF3D270C)
    ),
    ROYAL_AMETHYST(
        "Royal Amethyst",
        "شاهي ارغواني",
        "ارغوانی سلطنتی",
        Color(0xFFAB47BC),
        Color(0xFF7B1FA2),
        Color(0xFFE040FB),
        Color(0xFF1F0D2B),
        Color(0xFF331447)
    ),
    CRIMSON_RUBY(
        "Crimson Ruby",
        "یاقوت سور",
        "یاقوت سرخ",
        Color(0xFFE53935),
        Color(0xFFC62828),
        Color(0xFFFF5252),
        Color(0xFF260A0A),
        Color(0xFF3B1010)
    ),
    MOUNTAIN_TEAL(
        "Mountain Teal",
        "د غره شین",
        "سبز کوهستان",
        Color(0xFF00897B),
        Color(0xFF004D40),
        Color(0xFF64FFDA),
        Color(0xFF071E1C),
        Color(0xFF0E3834)
    ),
    CYBER_MIDNIGHT(
        "Cyber Midnight",
        "نیمه شپه نیلي",
        "نیلی نیمه شب",
        Color(0xFF3D5AFE),
        Color(0xFF1A237E),
        Color(0xFF536DFE),
        Color(0xFF0A0F24),
        Color(0xFF121B3D)
    ),
    ROSE_GOLD(
        "Rose Gold",
        "ګلابي زرین",
        "طلای گلبهی",
        Color(0xFFEC407A),
        Color(0xFFAD1457),
        Color(0xFFFF4081),
        Color(0xFF260C18),
        Color(0xFF3D1326)
    ),
    FOREST_PINE(
        "Forest Pine",
        "شنه نښتر",
        "کاج سرسبز",
        Color(0xFF43A047),
        Color(0xFF2E7D32),
        Color(0xFF76FF03),
        Color(0xFF0F1F10),
        Color(0xFF1B381C)
    ),
    TITANIUM_SLATE(
        "Titanium Slate",
        "ټایټانیوم فولاد",
        "فولاد تیتانیوم",
        Color(0xFF78909C),
        Color(0xFF455A64),
        Color(0xFFCFD8DC),
        Color(0xFF121619),
        Color(0xFF20262B)
    )
}

