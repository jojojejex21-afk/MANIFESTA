package com.manifesta.app.ui.affirmations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.manifesta.app.ManifestaApplication
import com.manifesta.app.R
import com.manifesta.app.data.affirmation.AffirmationRules
import com.manifesta.app.ui.components.ScreenTopBar
import com.manifesta.app.ui.components.SectionLabel
import com.manifesta.app.ui.theme.LavenderDeep
import com.manifesta.app.ui.theme.LavenderMid
import com.manifesta.app.ui.theme.White
import java.time.LocalDate

@Composable
fun AffirmationsScreen(onBack: () -> Unit) {
    val container = (LocalContext.current.applicationContext as ManifestaApplication).container
    val viewModel: AffirmationsViewModel = viewModel(
        key = "affirmations",
        factory = viewModelFactory {
            initializer { AffirmationsViewModel(container.affirmationRepository) }
        }
    )
    val texts = stringArrayResource(R.array.affirmations)
    val favoriteIds by viewModel.favorites.collectAsStateWithLifecycle()

    val epochDay = LocalDate.now().toEpochDay()
    val currentIndex = AffirmationRules.indexFor(epochDay, viewModel.offset, texts.size)
    val currentId = AffirmationRules.idFor(currentIndex)
    val favoriteIndexes = favoriteIds.mapNotNull { AffirmationRules.indexOfId(it) }
        .filter { it < texts.size }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "top") {
                ScreenTopBar(title = stringResource(R.string.feat_affirmations), onBack = onBack)
            }
            item(key = "hero") {
                HeroAffirmation(
                    text = texts[currentIndex],
                    isFavorite = currentId in favoriteIds,
                    onToggleFavorite = { viewModel.toggleFavorite(currentId) },
                    onNext = viewModel::next
                )
            }
            if (favoriteIndexes.isNotEmpty()) {
                item(key = "fav_label") { SectionLabel(R.string.aff_favorites) }
                items(favoriteIndexes, key = { "fav_$it" }) { index ->
                    AffirmationRow(
                        text = texts[index],
                        isFavorite = true,
                        onToggle = { viewModel.toggleFavorite(AffirmationRules.idFor(index)) }
                    )
                }
            }
            item(key = "all_label") { SectionLabel(R.string.aff_all) }
            items(texts.indices.toList(), key = { "all_$it" }) { index ->
                val id = AffirmationRules.idFor(index)
                AffirmationRow(
                    text = texts[index],
                    isFavorite = id in favoriteIds,
                    onToggle = { viewModel.toggleFavorite(id) }
                )
            }
        }
    }
}

@Composable
private fun HeroAffirmation(
    text: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(LavenderDeep, LavenderMid)))
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.today_affirmation_title),
            style = MaterialTheme.typography.titleMedium,
            color = White
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium,
            color = White
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.aff_favorite_remove else R.string.aff_favorite_add
                    ),
                    tint = White
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onNext) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = White)
                Spacer(Modifier.padding(start = 6.dp))
                Text(text = stringResource(R.string.aff_another), color = White)
            }
        }
    }
}

@Composable
private fun AffirmationRow(text: String, isFavorite: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.aff_favorite_remove else R.string.aff_favorite_add
                    ),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
