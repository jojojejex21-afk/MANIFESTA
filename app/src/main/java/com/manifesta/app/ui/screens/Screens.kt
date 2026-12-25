package com.manifesta.app.ui.screens

import androidx.compose.runtime.Composable
import com.manifesta.app.R
import com.manifesta.app.ui.model.FeatureItem
import com.manifesta.app.ui.model.Features

@Composable
fun ManifestScreen(onFeatureClick: (FeatureItem) -> Unit) = FeatureListScreen(
    title = R.string.nav_manifest,
    subtitle = R.string.manifest_subtitle,
    features = Features.manifest,
    onFeatureClick = onFeatureClick
)

@Composable
fun WellnessScreen(onFeatureClick: (FeatureItem) -> Unit) = FeatureListScreen(
    title = R.string.nav_wellness,
    subtitle = R.string.wellness_subtitle,
    features = Features.wellness,
    onFeatureClick = onFeatureClick
)

@Composable
fun ProgressScreen(onFeatureClick: (FeatureItem) -> Unit) = FeatureListScreen(
    title = R.string.nav_progress,
    subtitle = R.string.progress_subtitle,
    features = Features.progress,
    onFeatureClick = onFeatureClick
)
