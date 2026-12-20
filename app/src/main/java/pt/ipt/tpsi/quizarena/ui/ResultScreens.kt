package pt.ipt.tpsi.quizarena.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.ipt.tpsi.quizarena.data.PlayerScore
import pt.ipt.tpsi.quizarena.game.GameState
import pt.ipt.tpsi.quizarena.game.RoundKind
import pt.ipt.tpsi.quizarena.ui.theme.ArenaAccent
import pt.ipt.tpsi.quizarena.ui.theme.ArenaGreen
import pt.ipt.tpsi.quizarena.ui.theme.ArenaRed
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface2
import pt.ipt.tpsi.quizarena.ui.theme.Bronze
import pt.ipt.tpsi.quizarena.ui.theme.Gold
import pt.ipt.tpsi.quizarena.ui.theme.Silver

@Composable
fun WaitingScreen(state: GameState, onLeave: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RoundTopBar(state, onLeave)
        Column(
            Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(96.dp).background(ArenaAccent.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, Modifier.size(56.dp), tint = Color.White)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                if (state.round?.kind == RoundKind.EnergyCircuit) "Circuito concluído — a aguardar pelos restantes jogadores…"
                else "Resposta enviada — a aguardar pelos restantes jogadores…",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            if (state.totalPlayers > 0) {
                Text("${state.answered} de ${state.totalPlayers} jogadores já responderam")
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (state.answered.toFloat() / state.totalPlayers).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(0.8f).height(8.dp),
                )
            } else {
                CircularProgressIndicator()
            }
            state.circuitPoints?.let {
                Spacer(Modifier.height(20.dp))
                Pill("Circuito: +$it pontos", ArenaGreen.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun RoundResultScreen(state: GameState) {
    val round = state.round
    val end = state.roundEnd
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            round?.let { if (it.total > 0) "Fim da ronda ${it.index + 1} de ${it.total}" else "Fim da ronda ${it.index + 1}" } ?: "Fim da ronda",
            style = MaterialTheme.typography.headlineMedium,
        )

        when (round?.kind) {
            RoundKind.MultipleChoice -> {
                val correctIds = end?.correctOption?.ids.orEmpty().ifEmpty { listOfNotNull(end?.correctOption?.id) }
                val correctTexts = end?.correctOption?.texts.orEmpty().ifEmpty { listOfNotNull(end?.correctOption?.text) }
                val right = state.myAnswer != null && state.myAnswer in correctIds
                val (title, color, icon) = when {
                    state.myAnswer == null -> Triple("Não respondeste a tempo", ArenaSurface2, Icons.Filled.Info)
                    right -> Triple("Resposta certa!", ArenaGreen, Icons.Filled.Check)
                    else -> Triple("Resposta errada", ArenaRed, Icons.Filled.Close)
                }
                ResultBanner(title, color, icon, state.myRoundGain)
                if (correctTexts.isNotEmpty()) {
                    SectionCard {
                        Text("Resposta correta", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        correctTexts.forEach { Text(it, style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }
            RoundKind.EnergyCircuit -> {
                val total = round.circuit?.energyPoints?.size ?: 0
                val title = if (state.circuitCompleted) "Circuito concluído!" else "Circuito incompleto"
                ResultBanner(
                    title,
                    if (state.circuitCompleted) ArenaGreen else ArenaAccent,
                    if (state.circuitCompleted) Icons.Filled.Check else Icons.Filled.Info,
                    state.myRoundGain ?: state.circuitPoints,
                )
                SectionCard { Text("Nós ativados: ${state.circuitActivated} de $total") }
            }
            else -> ResultBanner("Ronda terminada", ArenaSurface2, Icons.Filled.Info, state.myRoundGain)
        }

        Text("Classificação", style = MaterialTheme.typography.titleLarge)
        ScoreTable(state.scores, state.playerName)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text("A aguardar a próxima ronda…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResultBanner(title: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, gain: Int?) {
    Row(
        Modifier.fillMaxWidth().background(color, RoundedCornerShape(20.dp)).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(40.dp), tint = Color.White)
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (gain != null) Text("+$gain", fontWeight = FontWeight.Black, fontSize = 26.sp)
    }
}

@Composable
fun GameOverScreen(state: GameState, onExit: () -> Unit) {
    val scores = state.finalScores
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Pódio final", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        val myPos = scores.indexOfFirst { it.name == state.playerName }
        if (myPos >= 0) {
            Text(
                "Ficaste em ${myPos + 1}º lugar com ${scores[myPos].score} pontos",
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Podium(scores.take(3))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (scores.size > 3) ScoreTable(scores, state.playerName)
        }
        Button(
            onClick = onExit,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Icon(Icons.Filled.Home, null); Spacer(Modifier.width(8.dp)); Text("Sair") }
    }
}

@Composable
private fun Podium(top: List<PlayerScore>) {
    // Ordem visual: 2º, 1º, 3º
    val slots = listOf(1 to 120.dp, 0 to 160.dp, 2 to 90.dp)
    Row(
        Modifier.fillMaxWidth().height(260.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        slots.forEach { (pos, height) ->
            val p = top.getOrNull(pos)
            PodiumColumn(pos, p, height, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumColumn(pos: Int, p: PlayerScore?, height: Dp, modifier: Modifier) {
    val color = when (pos) { 0 -> Gold; 1 -> Silver; else -> Bronze }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (p != null) {
            Avatar(p.name, avatarColor(p.name), 48)
            Spacer(Modifier.height(6.dp))
            Text(p.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${p.score} pts", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
        }
        Box(
            Modifier.fillMaxWidth().height(height).background(
                if (p != null) color else ArenaSurface, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text("${pos + 1}º", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.Black.copy(alpha = 0.7f), modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
fun ErrorScreen(message: String, onBack: () -> Unit) {
    CenteredColumn {
        Box(Modifier.size(88.dp).background(ArenaRed.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Info, null, Modifier.size(48.dp), tint = ArenaRed)
        }
        Spacer(Modifier.height(18.dp))
        Text(message, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Filled.Home, null); Spacer(Modifier.width(8.dp)); Text("Voltar ao início")
        }
    }
}
