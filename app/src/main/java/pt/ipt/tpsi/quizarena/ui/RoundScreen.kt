package pt.ipt.tpsi.quizarena.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.ipt.tpsi.quizarena.game.CircuitEngine
import pt.ipt.tpsi.quizarena.game.CircuitView
import pt.ipt.tpsi.quizarena.game.GameState
import pt.ipt.tpsi.quizarena.game.RoundInfo
import pt.ipt.tpsi.quizarena.game.RoundKind
import pt.ipt.tpsi.quizarena.sensor.Emulator
import pt.ipt.tpsi.quizarena.sensor.TiltSensor
import pt.ipt.tpsi.quizarena.ui.theme.ArenaAccent
import pt.ipt.tpsi.quizarena.ui.theme.ArenaBg
import pt.ipt.tpsi.quizarena.ui.theme.ArenaCyan
import pt.ipt.tpsi.quizarena.ui.theme.ArenaGreen
import pt.ipt.tpsi.quizarena.ui.theme.ArenaRed
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface2
import pt.ipt.tpsi.quizarena.ui.theme.ArenaYellow
import pt.ipt.tpsi.quizarena.ui.theme.OptionColors

/** Barra superior comum: "Ronda X de Y" + cronómetro decrescente. */
@Composable
fun RoundTopBar(state: GameState, onLeave: () -> Unit) {
    val round = state.round ?: return
    val fraction by animateFloatAsState(
        if (round.timeS > 0) state.secondsLeft / round.timeS.toFloat() else 0f, label = "timer",
    )
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (round.total > 0) "Ronda ${round.index + 1} de ${round.total}" else "Ronda ${round.index + 1}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            val urgent = state.secondsLeft <= 5
            Box(
                Modifier.size(52.dp).background(if (urgent) ArenaRed else ArenaAccent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("${state.secondsLeft}", fontWeight = FontWeight.Black, fontSize = 20.sp) }
            IconButton(onClick = onLeave) { Icon(Icons.Filled.Close, contentDescription = "Sair da sala") }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (state.secondsLeft <= 5) ArenaRed else ArenaCyan,
            trackColor = ArenaSurface2,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
fun RoundScreen(
    state: GameState,
    circuit: CircuitView,
    onAnswer: (String) -> Unit,
    onTilt: (Float, Float) -> Unit,
    onRecalibrate: () -> Unit,
    onSensorMissing: (Boolean) -> Unit,
    onLeave: () -> Unit,
    onManualTilt: (Float, Float) -> Unit = { _, _ -> },
) {
    val round = state.round ?: return
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RoundTopBar(state, onLeave)
        when (round.kind) {
            RoundKind.MultipleChoice -> MultipleChoice(round, state, onAnswer)
            RoundKind.EnergyCircuit -> EnergyCircuit(round, state, circuit, onTilt, onRecalibrate, onSensorMissing, onManualTilt)
            RoundKind.Unsupported -> UnsupportedRound(round)
        }
    }
}

@Composable
private fun MultipleChoice(round: RoundInfo, state: GameState, onAnswer: (String) -> Unit) {
    val locked = state.myAnswer != null || state.timeUp
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            Text(round.challenge.prompt, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            round.challenge.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        round.challenge.options.forEachIndexed { i, opt ->
            val color = OptionColors[i % OptionColors.size]
            val chosen = state.myAnswer == opt.id
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (locked && !chosen) 0.45f else 1f)
                    .background(color, RoundedCornerShape(18.dp))
                    .then(if (chosen) Modifier.border(3.dp, Color.White, RoundedCornerShape(18.dp)) else Modifier)
                    .clickable(enabled = !locked) { onAnswer(opt.id) }
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(34.dp).background(Color.Black.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(('A' + i).toString(), fontWeight = FontWeight.Black, color = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Text(opt.text, color = if (color == ArenaYellow) Color.Black else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        }
        if (state.timeUp && state.myAnswer == null) {
            Text("Tempo esgotado!", color = ArenaRed, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EnergyCircuit(
    round: RoundInfo,
    state: GameState,
    view: CircuitView,
    onTilt: (Float, Float) -> Unit,
    onRecalibrate: () -> Unit,
    onSensorMissing: (Boolean) -> Unit,
    onManualTilt: (Float, Float) -> Unit,
) {
    val params = round.circuit ?: return
    val context = LocalContext.current
    val sensor = remember { TiltSensor(context.applicationContext, onTilt) }
    DisposableEffect(round.index) {
        onSensorMissing(!sensor.isAvailable)
        sensor.start()
        onDispose { sensor.stop() }
    }

    Text(round.challenge.prompt, style = MaterialTheme.typography.titleLarge)
    round.challenge.description?.takeIf { it.isNotBlank() }?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Nós ativados: ${view.activeCount}/${params.energyPoints.size}" +
                if (view.activeCount >= params.energyPoints.size) " — vai para a meta!" else "",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onRecalibrate) {
            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Calibrar")
        }
    }

    if (view.sensorMissing) {
        Text("Este dispositivo não tem acelerómetro — não é possível jogar esta ronda.", color = ArenaRed)
    }

    // Arena quadrada: as coordenadas normalizadas [0,1] são convertidas para píxeis do Canvas.
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(Brush.radialGradient(listOf(ArenaSurface2, ArenaBg)), RoundedCornerShape(20.dp))
            .border(2.dp, ArenaAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val unit = minOf(w, h)
            fun px(x: Double, y: Double) = Offset((x * w).toFloat(), (y * h).toFloat())

            // Linhas tracejadas a ligar a sequência de nós até à meta.
            val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))
            val pts = params.energyPoints.map { px(it.x, it.y) } + listOfNotNull(params.goal?.let { px(it.x, it.y) })
            pts.zipWithNext().forEach { (a, b) ->
                drawLine(Color.White.copy(alpha = 0.18f), a, b, strokeWidth = 4f, pathEffect = dash)
            }

            // Meta
            params.goal?.let { g ->
                val c = px(g.x, g.y)
                val r = (g.radius * unit).toFloat()
                val ready = view.activeCount >= params.energyPoints.size
                drawCircle(ArenaGreen.copy(alpha = if (ready) 0.35f else 0.12f), r, c)
                drawCircle(ArenaGreen.copy(alpha = if (ready) 1f else 0.4f), r, c, style = Stroke(5f))
                if (ready) drawHoldArc(c, r, view.holdFraction, ArenaGreen)
            }

            // Nós de energia
            params.energyPoints.forEachIndexed { i, p ->
                val c = px(p.x, p.y)
                val r = (p.radius * unit).toFloat()
                val done = i < view.activeCount
                val next = i == view.activeCount
                val color = when { done -> ArenaYellow; next -> ArenaCyan; else -> Color.White.copy(alpha = 0.35f) }
                drawCircle(color.copy(alpha = if (done) 0.55f else 0.18f), r, c)
                drawCircle(color, r, c, style = Stroke(if (next) 6f else 3f))
                if (next) drawHoldArc(c, r, view.holdFraction, ArenaCyan)
            }

            // Esfera do jogador
            val ball = Offset(view.x * w, view.y * h)
            val br = (CircuitEngine.BALL_RADIUS * unit).toFloat()
            drawCircle(ArenaAccent.copy(alpha = 0.35f), br * 1.8f, ball)
            drawCircle(Brush.radialGradient(listOf(Color.White, ArenaAccent), center = ball, radius = br), br, ball)
        }
        // Números dos nós (texto simples por cima do Canvas)
        params.energyPoints.forEachIndexed { i, p -> NodeLabel(i + 1, p.x.toFloat(), p.y.toFloat()) }
    }

    // Só no emulador do Android Studio (sem acelerómetro físico); num telemóvel nunca aparecem.
    if (Emulator.isRunning) TestArrows(onManualTilt)

    if (state.timeUp && !state.circuitSubmitted) {
        Text(
            "Tempo esgotado! Os nós ativados contam para a pontuação.",
            color = ArenaRed, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    } else {
        Text(
            "Inclina o telemóvel para guiar a esfera. Mantém-na dentro de cada nó até o anel encher.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Setas para o emulador ([Emulator.isRunning]), que não tem um acelerómetro físico para inclinar.
 * Enquanto uma seta está premida, soma uma inclinação fixa à do acelerómetro (simula inclinar o
 * telemóvel); a física e o envio de `progress` são os mesmos do jogo real.
 */
@Composable
private fun TestArrows(onManualTilt: (Float, Float) -> Unit) {
    DisposableEffect(Unit) { onDispose { onManualTilt(0f, 0f) } }
    Text("Emulador: setas para simular a inclinação (num telemóvel inclina-se o aparelho)", color = ArenaYellow, style = MaterialTheme.typography.labelMedium,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TestArrow(Icons.Filled.KeyboardArrowLeft, "Esquerda") { onManualTilt(if (it) -TEST_TILT else 0f, 0f) }
        TestArrow(Icons.Filled.KeyboardArrowUp, "Cima") { onManualTilt(0f, if (it) -TEST_TILT else 0f) }
        TestArrow(Icons.Filled.KeyboardArrowDown, "Baixo") { onManualTilt(0f, if (it) TEST_TILT else 0f) }
        TestArrow(Icons.Filled.KeyboardArrowRight, "Direita") { onManualTilt(if (it) TEST_TILT else 0f, 0f) }
    }
}

private const val TEST_TILT = 0.3f

@Composable
private fun TestArrow(icon: ImageVector, label: String, onPressed: (Boolean) -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .background(ArenaSurface2, CircleShape)
            .border(2.dp, ArenaYellow.copy(alpha = 0.7f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onPressed(true)
                    tryAwaitRelease()
                    onPressed(false)
                })
            },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(36.dp), tint = ArenaYellow) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHoldArc(c: Offset, r: Float, fraction: Float, color: Color) {
    if (fraction <= 0f) return
    val rr = r + 10f
    drawArc(
        color, -90f, 360f * fraction, useCenter = false,
        topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2, rr * 2),
        style = Stroke(7f, cap = StrokeCap.Round),
    )
}

@Composable
private fun NodeLabel(n: Int, x: Float, y: Float) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val dx = maxWidth * x - 8.dp
        val dy = maxHeight * y - 10.dp
        Text(
            "$n",
            modifier = Modifier.padding(start = dx.coerceAtLeast(0.dp), top = dy.coerceAtLeast(0.dp)),
            fontWeight = FontWeight.Black,
            color = Color.White,
        )
    }
}

@Composable
private fun UnsupportedRound(round: RoundInfo) {
    SectionCard {
        Text("Tipo não suportado nesta versão", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(round.challenge.prompt.ifBlank { "Aguarda pela próxima ronda." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
