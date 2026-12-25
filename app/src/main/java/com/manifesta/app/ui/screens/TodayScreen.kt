package com.manifesta.app.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manifesta.app.R
import com.manifesta.app.data.affirmation.AffirmationRules
import com.manifesta.app.ui.components.FeatureCard
import com.manifesta.app.ui.components.SectionLabel
import com.manifesta.app.ui.model.FeatureItem
import com.manifesta.app.ui.model.Features
import com.manifesta.app.ui.theme.LavenderDeep
import com.manifesta.app.ui.theme.LavenderMid
import com.manifesta.app.ui.theme.White
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(
    onFeatureClick: (FeatureItem) -> Unit,
    onOpenSettings: () -> Unit
) {
    val greeting = remember { greetingRes(LocalTime.now().hour) }
    val affirmations = stringArrayResource(R.array.affirmations)
    val todayAffirmation = affirmations[
        AffirmationRules.indexFor(LocalDate.now().toEpochDay(), 0, affirmations.size)
    ]

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "topbar") { SettingsButtonRow(onOpenSettings) }
            item(key = "hero") { HeroCard(greeting) }
            item(key = "section") { SectionLabel(R.string.today_section) }
            items(Features.today, key = { it.id }) { feature ->
                FeatureCard(
                    item = feature,
                    onClick = { onFeatureClick(feature) },
                    descriptionOverride = if (feature.id == "today_affirmation") todayAffirmation else null
                )
            }
        }
    }
}

@StringRes
private fun greetingRes(hour: Int): Int = when {
    hour < 5 -> R.string.greeting_night
    hour < 11 -> R.string.greeting_morning
    hour < 15 -> R.string.greeting_afternoon
    hour < 19 -> R.string.greeting_evening
    else -> R.string.greeting_night
}

@Composable
private fun HeroCard(@StringRes greeting: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(LavenderDeep, LavenderMid)))
            .drawBehind {
                // Lingkaran dekoratif lembut agar kartu terasa berlapis, tanpa membebani performa.
                drawCircle(
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
                drawCircle(
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.30f,
                    center = Offset(size.width * 0.05f, size.height * 1.05f)
                )
            }
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = stringResource(greeting),
                style = MaterialTheme.typography.titleMedium,
                color = White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.headlineMedium,
                color = White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.today_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = White
            )
        }
    }
}

@Composable
private fun SettingsButtonRow(onOpenSettings: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.settings_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
