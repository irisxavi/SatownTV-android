package io.satown.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.satown.tv.data.ContentRow
import io.satown.tv.data.Movie
import io.satown.tv.data.RowKind
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary

@Composable
fun ContentRowView(
    row: ContentRow,
    onMovieClick: (Movie) -> Unit = {},
    onViewAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = row.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            TextButton(onClick = { onViewAll?.invoke() }) {
                Text("Tất cả →", fontSize = 12.sp, color = Muted)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (row.kind == RowKind.CONTINUE_WATCHING) {
                items(row.items, key = { it.id }) { movie ->
                    EpisodeCard(
                        movie = movie,
                        onClick = { onMovieClick(movie) },
                        modifier = Modifier.width(160.dp),
                    )
                }
            } else {
                items(row.items, key = { it.id }) { movie ->
                    MovieCard(
                        movie = movie,
                        onClick = { onMovieClick(movie) },
                        modifier = Modifier.width(100.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
