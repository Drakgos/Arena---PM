package pt.ipt.tpsi.quizarena.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.ipt.tpsi.quizarena.data.PlayerScore
import pt.ipt.tpsi.quizarena.ui.theme.ArenaAccent
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface2
import pt.ipt.tpsi.quizarena.ui.theme.Bronze
import pt.ipt.tpsi.quizarena.ui.theme.Gold
import pt.ipt.tpsi.quizarena.ui.theme.Silver

/** Avatar circular com a inicial do nome (texto simples, sem interpretação). */
@Composable
fun Avatar(name: String, color: Color = ArenaAccent, size: Int = 36) {
    Box(
        Modifier.size(size.dp).background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

fun avatarColor(name: String): Color {
    val palette = listOf(
        Color(0xFF7C5CFF), Color(0xFFEF476F), Color(0xFF06D6A0),
        Color(0xFF4CC9F0), Color(0xFFFF9F1C), Color(0xFFB5179E),
    )
    return palette[(name.hashCode() and 0x7fffffff) % palette.size]
}

/** Tabela classificativa. Destaca o jogador local. */
@Composable
fun ScoreTable(scores: List<PlayerScore>, me: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        scores.forEachIndexed { i, p ->
            val mine = p.name == me
            val medal = when (i) { 0 -> Gold; 1 -> Silver; 2 -> Bronze; else -> null }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(if (mine) ArenaAccent.copy(alpha = 0.35f) else ArenaSurface, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${i + 1}º",
                    color = medal ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.width(36.dp),
                )
                Avatar(p.name, avatarColor(p.name), 30)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (mine) "${p.name} (tu)" else p.name,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal,
                )
                Text("${p.score} pts", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
fun CenteredColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
fun Pill(text: String, color: Color = ArenaSurface2) {
    Text(
        text,
        modifier = Modifier.background(color, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelLarge,
    )
}
