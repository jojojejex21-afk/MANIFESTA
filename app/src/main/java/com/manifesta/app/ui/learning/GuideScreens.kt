package com.manifesta.app.ui.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manifesta.app.R
import com.manifesta.app.ui.components.IconBadge
import com.manifesta.app.ui.components.ScreenTopBar

@Composable
fun GuideListScreen(onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val titles = stringArrayResource(R.array.guide_titles)
    val summaries = stringArrayResource(R.array.guide_summaries)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp)
        ) {
            ScreenTopBar(title = stringResource(R.string.feat_loa), onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "intro") {
                    Text(
                        text = stringResource(R.string.guide_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                items(titles.size, key = { it }) { index ->
                    Card(
                        onClick = { onOpen(index) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IconBadge(Icons.Outlined.Psychology)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = titles[index],
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = summaries[index],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GuideItemScreen(index: Int, onBack: () -> Unit) {
    val safeIndex = index.coerceIn(0, LearningContent.guideBodies.size - 1)
    val titles = stringArrayResource(R.array.guide_titles)
    val body = stringArrayResource(LearningContent.guideBodies[safeIndex])

    LessonReader(
        barTitle = stringResource(R.string.feat_loa),
        label = stringResource(R.string.guide_principle_n, safeIndex + 1),
        title = titles[safeIndex],
        paragraphs = body,
        onBack = onBack
    )
}
