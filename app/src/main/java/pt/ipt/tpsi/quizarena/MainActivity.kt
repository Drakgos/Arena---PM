package pt.ipt.tpsi.quizarena

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pt.ipt.tpsi.quizarena.game.GameViewModel
import pt.ipt.tpsi.quizarena.game.Phase
import pt.ipt.tpsi.quizarena.ui.ConnectingScreen
import pt.ipt.tpsi.quizarena.ui.EntryScreen
import pt.ipt.tpsi.quizarena.ui.ErrorScreen
import pt.ipt.tpsi.quizarena.ui.GameOverScreen
import pt.ipt.tpsi.quizarena.ui.LobbyScreen
import pt.ipt.tpsi.quizarena.ui.RoundResultScreen
import pt.ipt.tpsi.quizarena.ui.RoundScreen
import pt.ipt.tpsi.quizarena.ui.WaitingScreen
import pt.ipt.tpsi.quizarena.ui.theme.QuizArenaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Tema sempre escuro: ícones claros nas barras do sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { QuizArenaTheme { QuizArenaApp() } }
    }

    /** Mantém o ecrã ligado durante a partida (sem permissões adicionais). */
    fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
fun QuizArenaApp(vm: GameViewModel = viewModel()) {
    val entry by vm.entry.collectAsStateWithLifecycle()
    val game by vm.game.collectAsStateWithLifecycle()
    val circuit by vm.circuit.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val activity = androidx.compose.ui.platform.LocalContext.current as? MainActivity

    LaunchedEffect(Unit) {
        vm.snackbar.collect { msg ->
            snackbarHost.currentSnackbarData?.dismiss()
            snackbarHost.showSnackbar(msg)
        }
    }
    LaunchedEffect(game.phase) {
        activity?.keepScreenOn(game.phase != Phase.Entry && game.phase != Phase.Error)
    }

    val inRoom = game.phase !in setOf(Phase.Entry, Phase.Error, Phase.GameOver)
    BackHandler(enabled = inRoom) { confirmLeave = true }
    BackHandler(enabled = game.phase == Phase.Error || game.phase == Phase.GameOver) { vm.leave() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            AnimatedContent(
                targetState = game.phase,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "phase",
            ) { phase ->
                when (phase) {
                    Phase.Entry -> EntryScreen(
                        state = entry,
                        initialName = vm.savedName,
                        initialCreationCode = vm.savedCreationCode,
                        onJoin = vm::joinRoom,
                        onCreate = vm::createRoom,
                        onReloadLevels = vm::loadLevels,
                    )
                    Phase.Connecting -> ConnectingScreen(game.code)
                    Phase.Lobby -> LobbyScreen(
                        state = game,
                        onStart = vm::startGame,
                        onLeave = { confirmLeave = true },
                        onCopied = { scope.launch { snackbarHost.showSnackbar("Código copiado") } },
                    )
                    Phase.Round -> RoundScreen(
                        state = game,
                        circuit = circuit,
                        onAnswer = vm::answer,
                        onTilt = vm::onTilt,
                        onRecalibrate = vm::recalibrate,
                        onSensorMissing = vm::setSensorMissing,
                        onLeave = { confirmLeave = true },
                        onManualTilt = vm::manualTilt,
                    )
                    Phase.Waiting -> WaitingScreen(game, onLeave = { confirmLeave = true })
                    Phase.RoundResult -> RoundResultScreen(game)
                    Phase.GameOver -> GameOverScreen(game, onExit = vm::leave)
                    Phase.Error -> ErrorScreen(game.errorMessage ?: "Ocorreu um erro", onBack = vm::leave)
                }
            }
        }
    }

    if (confirmLeave && inRoom) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Sair da sala?") },
            text = { Text("Vais sair da sala ${game.code}. Os pontos já obtidos ficam registados no servidor.") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; vm.leave() }) { Text("Sair") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Ficar") } },
        )
    }
}
