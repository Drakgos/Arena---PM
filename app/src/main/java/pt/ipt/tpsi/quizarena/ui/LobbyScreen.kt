package pt.ipt.tpsi.quizarena.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.ipt.tpsi.quizarena.game.GameState
import pt.ipt.tpsi.quizarena.ui.theme.ArenaAccent
import pt.ipt.tpsi.quizarena.ui.theme.ArenaCyan
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface
import pt.ipt.tpsi.quizarena.ui.theme.ArenaYellow

@Composable
fun ConnectingScreen(code: String) {
    CenteredColumn {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("A entrar na sala $code…")
    }
}

@Composable
fun LobbyScreen(state: GameState, onStart: () -> Unit, onLeave: () -> Unit, onCopied: () -> Unit) {
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lobby", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onLeave) { Icon(Icons.Filled.Close, contentDescription = "Sair da sala") }
        }

        // Código da sala em destaque
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(ArenaAccent, ArenaCyan)), RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Código da sala", fontWeight = FontWeight.Medium)
            Text(state.code, style = MaterialTheme.typography.displayLarge)
            state.levelName?.let { Text("Nível: $it") }
        }
        Button(
            onClick = { clipboard.setText(AnnotatedString(state.code)); onCopied() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Copiar código") }

        Text(
            "Jogadores (${state.players.size}${if (state.maxPlayers > 0) "/${state.maxPlayers}" else ""})",
            style = MaterialTheme.typography.titleLarge,
        )
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Sem `key` por nome: o servidor permite nomes repetidos.
            items(state.players) { p ->
                Row(
                    Modifier.fillMaxWidth().background(ArenaSurface, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(p.name, avatarColor(p.name))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (p.name == state.playerName) "${p.name} (tu)" else p.name,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!state.host.isNullOrBlank() && p.name == state.host) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = ArenaYellow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("anfitrião", color = ArenaYellow, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (state.sessionActiveOnJoin) {
            Text("A partida já está a decorrer — vais entrar na próxima ronda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.isCreator) {
            Button(
                onClick = onStart,
                enabled = !state.starting && state.players.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (state.starting) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else { Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Começar Jogo") }
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("A aguardar que o anfitrião comece o jogo…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
