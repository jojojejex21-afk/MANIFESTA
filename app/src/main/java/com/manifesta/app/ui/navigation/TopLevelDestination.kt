package com.manifesta.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.manifesta.app.R

enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Outlined.WbSunny, Icons.Filled.WbSunny),
    MANIFEST("manifest", R.string.nav_manifest, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    WELLNESS("wellness", R.string.nav_wellness, Icons.Outlined.SelfImprovement, Icons.Filled.SelfImprovement),
    PROGRESS("progress", R.string.nav_progress, Icons.Outlined.Insights, Icons.Filled.Insights)
}
