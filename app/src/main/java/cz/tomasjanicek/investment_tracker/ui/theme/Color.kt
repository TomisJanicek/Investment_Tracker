package cz.tomasjanicek.investment_tracker.ui.theme

import androidx.compose.ui.graphics.Color

object AppColors {
    // Primární paleta
    val MidnightNavy = Color(0xFF0A2540)
    val DeepNavy = Color(0xFF061A2E)
    val NavyLight = Color(0xFF173A5E)
    val MutedGold = Color(0xFFDCA11C)
    val GoldSoft = Color(0xFFF3D98E)
    val ParchmentSurface = Color(0xFFF1F1E6)
    val ParchmentContainer = Color(0xFFE7E6D6)
    val PeriwinkleBlue = Color(0xFFB0C3E7)

    // Sémantické barvy (Zisk/Ztráta)
    val ProfitGreen = Color(0xFF2E7D32)
    val ProfitGreenLight = Color(0xFF7BC67E)
    val LossRed = Color(0xFFD32F2F)
    val LossRedLight = Color(0xFFFF8A80)

    // Tmavý režim
    val NightBackground = Color(0xFF07131F)
    val NightSurface = Color(0xFF0E1E30)
    val NightSurfaceHigh = Color(0xFF16293F)
    val NightOnSurface = Color(0xFFE6EAF0)
    val NightOnSurfaceVariant = Color(0xFFA9B6C8)

    /**
     * Paleta pro grafy alokace – drží se identity Navy/Gold, odstíny jsou
     * dostatečně rozlišitelné vedle sebe i v tmavém režimu.
     */
    val Chart = listOf(
        Color(0xFF2F5D8C), // ocelová modrá
        Color(0xFFDCA11C), // zlatá
        Color(0xFF6E9BD1), // světle modrá
        Color(0xFF3E8E6B), // šalvějová zelená
        Color(0xFFB5652B), // měděná
        Color(0xFF8C7BC0), // levandulová
        Color(0xFFC9A66B), // pískovcová
        Color(0xFF4FA3A5), // petrolejová
        Color(0xFFA34E6A), // vínová
        Color(0xFF7D8A99)  // šedomodrá (ostatní)
    )
}
