package io.satown.tv.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.ui.theme.GlassFill
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.liquidGlass
import io.satown.tv.ui.theme.liquidGlassActive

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

@Composable
fun CategoryPills(
    selectedGenre: String?,
    onGenreSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(GENRE_PILLS) { _, (genre, label) ->
            val isSelected = genre == selectedGenre
            val shape = RoundedCornerShape(20.dp)
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) TextPrimary else Muted,
                modifier = Modifier
                    .clip(shape)
                    .then(
                        if (isSelected) Modifier.liquidGlassActive(shape, glowColor = NeonCyan)
                        else Modifier.liquidGlass(shape, fill = GlassFill)
                    )
                    .clickable { onGenreSelected(genre) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}
