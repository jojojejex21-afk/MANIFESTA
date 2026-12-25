package com.manifesta.app.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.manifesta.app.ui.components.FeatureCard
import com.manifesta.app.ui.components.ScreenHeader
import com.manifesta.app.ui.model.FeatureItem

@Composable
fun FeatureListScreen(
    @StringRes title: Int,
    @StringRes subtitle: Int,
    features: List<FeatureItem>,
    onFeatureClick: (FeatureItem) -> Unit
) {
    // Lebar konten dibatasi agar tetap rapi di tablet dan layar lebar.
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") { ScreenHeader(title = title, subtitle = subtitle) }
            items(features, key = { it.id }) { feature ->
                FeatureCard(item = feature, onClick = { onFeatureClick(feature) })
            }
        }
    }
}
