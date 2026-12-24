package io.satown.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

// Matches common Jellyfin genres — "All" clears the filter
private val GENRE_PILLS = listOf(
    null to "🎬 Tất cả",
    "Action" to "⚔️ Action",
    "Comedy" to "😂 Comedy",
    "Drama" to "🎭 Drama",
    "Romance" to "💕 Romance",
    "Animation" to "✨ Animation",
    "Horror" to "👻 Horror",
    "Science Fiction" to "🚀 Sci-Fi",
    "Thriller" to "🔪 Thriller",
    "Documentary" to "📽️ Documentary",
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CategoryPills(
    selectedGenre: String?,
    onGenreSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(GENRE_PILLS) { _, (genre, label) ->
            val isSelected = genre == selectedGenre
            Surface(
                onClick = { onGenreSelected(genre) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(30.dp)),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (isSelected) Color.Transparent else GlassCard,
                    focusedContainerColor = if (isSelected) Color.Transparent else Color(0xFF2A3060),
                ),
                modifier = Modifier.then(
                    if (isSelected) Modifier.clip(RoundedCornerShape(30.dp)).background(AccentGradient)
                    else Modifier,
                ),
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) TextPrimary else Muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}
