package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.Award
import com.example.domain.model.GameState
import com.example.domain.model.UniformConfig

enum class RegaliaPage(val title: String) { UNIFORM("Uniform Studio"), AWARDS("Awards") }

/** Uniforms and awards together: what the corps wears, and what it has earned. */
@Composable
fun RegaliaScreen(
    game: GameState,
    contentPadding: PaddingValues,
    page: RegaliaPage,
    onPage: (RegaliaPage) -> Unit,
    onUniform: (UniformConfig) -> Unit,
    onConfer: (Award, String) -> Unit,
    onSettleReview: (Int, Boolean) -> Unit,
    onAdjourn: () -> Unit = {}
) {
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            RegaliaPage.entries.forEachIndexed { i, p ->
                val label = if (p == RegaliaPage.AWARDS && game.academy.reviews.isNotEmpty()) "${p.title} (${game.academy.reviews.size})" else p.title
                SegmentedButton(selected = page == p, onClick = { onPage(p) }, shape = SegmentedButtonDefaults.itemShape(i, RegaliaPage.entries.size)) { Text(label) }
            }
        }
        Box(Modifier.weight(1f)) {
            when (page) {
                RegaliaPage.UNIFORM -> UniformStudioScreen(game, PaddingValues(), onUniform)
                RegaliaPage.AWARDS -> AwardsScreen(game, PaddingValues(), onConfer, onSettleReview, onAdjourn)
            }
        }
    }
}
