package pt.ipt.tpsi.quizarena.game

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import pt.ipt.tpsi.quizarena.Config
import pt.ipt.tpsi.quizarena.data.ApiClient
import pt.ipt.tpsi.quizarena.data.ArenaException
import pt.ipt.tpsi.quizarena.data.Level
import pt.ipt.tpsi.quizarena.data.Messages
import pt.ipt.tpsi.quizarena.data.PlayerScore
import pt.ipt.tpsi.quizarena.data.Protocol
import pt.ipt.tpsi.quizarena.data.RoundStartData
import pt.ipt.tpsi.quizarena.data.ServerEvent
import pt.ipt.tpsi.quizarena.data.SessionInfo
import pt.ipt.tpsi.quizarena.data.GameSocket
import pt.ipt.tpsi.quizarena.data.SocketEvent
import java.util.concurrent.TimeUnit

/**
 * Máquina de estados do cliente. O servidor é a autoridade: a app só envia inputs
 * e mostra o que recebe (pontuações nunca são recalculadas localmente).
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .pingInterval(0, TimeUnit.SECONDS)
        .build()
    private val api = ApiClient(http)
    private val socket = GameSocket(http)
    private val prefs = app.getSharedPreferences("quiz_arena", Context.MODE_PRIVATE)

    private val _entry = MutableStateFlow(EntryState())
    val entry: StateFlow<EntryState> = _entry.asStateFlow()

    private val _game = MutableStateFlow(GameState())
    val game: StateFlow<GameState> = _game.asStateFlow()

    private val _circuit = MutableStateFlow(CircuitView())
    val circuit: StateFlow<CircuitView> = _circuit.asStateFlow()

    /** Alertas não intrusivos (Snackbar). */
    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar

    val savedName: String get() = prefs.getString(KEY_NAME, "") ?: ""
    val savedCreationCode: String get() = prefs.getString(KEY_CREATION, "") ?: ""

    private var socketJob: Job? = null
    private var pingJob: Job? = null
    private var timerJob: Job? = null
    private var circuitJob: Job? = null
    private var progressJob: Job? = null
    private var engine: CircuitEngine? = null
    private var roundStartedAt = 0L

    @Volatile private var tiltX = 0f
    @Volatile private var tiltY = 0f
    @Volatile private var calibX = 0f
    @Volatile private var calibY = 0f
    @Volatile private var needsCalibration = true

    init { loadLevels() }

    // ===================================================================== Entrada

    fun loadLevels() {
        if (_entry.value.levelsLoading) return
        _entry.update { it.copy(levelsLoading = true, levelsError = null) }
        viewModelScope.launch {
            try {
                val levels = api.levels()
                _entry.update { it.copy(levels = levels, levelsLoading = false) }
            } catch (e: ArenaException) {
                _entry.update { it.copy(levelsLoading = false, levelsError = e.userMessage) }
            }
        }
    }

    /** Valida o nome; devolve a mensagem de erro ou `null` se for válido. */
    fun validateName(name: String): String? = when {
        name.isBlank() -> "Indica o teu nome ou alcunha"
        name.trim().length > Config.MAX_NAME_LENGTH -> "O nome pode ter no máximo ${Config.MAX_NAME_LENGTH} caracteres"
        else -> null
    }

    fun validateCode(code: String): String? =
        if (Regex("^[A-Za-z0-9]{${Config.ROOM_CODE_LENGTH}}$").matches(code.trim())) null
        else "O código da sala tem ${Config.ROOM_CODE_LENGTH} caracteres (letras e números)"

    /** Entrar numa sala existente através do código. */
    fun joinRoom(rawCode: String, rawName: String) {
        val name = rawName.trim()
        val code = rawCode.trim().uppercase()
        validateName(name)?.let { snack(it); return }
        validateCode(code)?.let { snack(it); return }
        prefs.edit().putString(KEY_NAME, name).apply()

        _entry.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val info = api.session(code)
                when {
                    info.isFinished -> throw ArenaException("Esta sessão já terminou")
                    info.maxPlayers > 0 && info.effectivePlayerCount >= info.maxPlayers -> throw ArenaException("Sala cheia")
                    // O servidor aceita nomes repetidos, o que tornaria a classificação ambígua.
                    info.players.any { it.name.equals(name, ignoreCase = true) } ->
                        throw ArenaException("Esse nome já está a ser usado nesta sala")
                }
                connect(info, name, isCreator = false)
            } catch (e: ArenaException) {
                snack(e.userMessage)
            } finally {
                _entry.update { it.copy(busy = false) }
            }
        }
    }

    /** Criar sala de teste a partir de um nível publicado. */
    fun createRoom(level: Level, rawName: String, creationCode: String) {
        val name = rawName.trim()
        validateName(name)?.let { snack(it); return }
        prefs.edit().putString(KEY_NAME, name).putString(KEY_CREATION, creationCode.trim()).apply()

        _entry.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val info = api.createSession(level.id, creationCode)
                connect(info, name, isCreator = true, levelName = level.displayName)
            } catch (e: ArenaException) {
                snack(e.userMessage)
            } finally {
                _entry.update { it.copy(busy = false) }
            }
        }
    }

    // ===================================================================== Ligação

    private fun connect(info: SessionInfo, name: String, isCreator: Boolean, levelName: String? = null) {
        stopAllJobs()
        _game.value = GameState(
            phase = Phase.Connecting,
            code = info.code.uppercase(),
            levelName = levelName ?: _entry.value.levels.firstOrNull { it.id == info.levelId }?.displayName ?: info.levelId,
            playerName = name,
            isCreator = isCreator,
            host = info.host,
            players = info.players,
            maxPlayers = info.maxPlayers,
        )
        socketJob = viewModelScope.launch {
            socket.connect(info.code.uppercase(), name).collect { ev ->
                when (ev) {
                    SocketEvent.Open -> startPing()
                    is SocketEvent.Message -> onServerEvent(ev.event)
                    is SocketEvent.Closed -> onSocketLost(if (ev.code in 4000..4999) Messages.closeCode(ev.code, ev.reason) else null)
                    is SocketEvent.Failure -> onSocketLost(null)
                    // Nota: o servidor real rejeita salas inexistentes no handshake (fecho 1006),
                    // por isso confirmamos por HTTP em onSocketLost quando ainda estamos a ligar.
                }
            }
        }
    }

    private fun startPing() {
        pingJob?.cancel()
        pingJob = viewModelScope.launch {
            while (isActive) {
                delay(Config.PING_INTERVAL_MS)
                socket.send(Protocol.ping())
            }
        }
    }

    private fun onSocketLost(message: String?) {
        stopAllJobs()
        val g = _game.value
        if (g.phase == Phase.GameOver || g.phase == Phase.Entry) return
        // Se a partida já estava a decorrer, tentamos recuperar o pódio final por HTTP.
        if (message == null && g.phase != Phase.Connecting) {
            viewModelScope.launch {
                try {
                    val r = api.results(g.code)
                    if (r.status == "finished" && r.scores.isNotEmpty()) {
                        _game.update { it.copy(phase = Phase.GameOver, finalScores = r.scores) }
                        return@launch
                    }
                } catch (_: ArenaException) { }
                fail(Messages.CONNECTION_LOST)
            }
        } else if (message == null) {
            viewModelScope.launch {
                val reason = try {
                    val info = api.session(g.code)
                    if (info.isFinished) "Esta sessão já terminou" else Messages.CONNECTION_LOST
                } catch (e: ArenaException) {
                    e.userMessage
                }
                fail(reason)
            }
        } else {
            fail(message)
        }
    }

    private fun fail(message: String) {
        stopAllJobs()
        socket.close()
        _game.update { it.copy(phase = Phase.Error, errorMessage = message) }
    }

    /** Saída limpa: fecha o WebSocket com o código 1000 e regressa ao ecrã inicial. */
    fun leave() {
        stopAllJobs()
        socketJob?.cancel()
        socket.close()
        _game.value = GameState()
        _circuit.value = CircuitView()
        loadLevels()
    }

    fun startGame() {
        val g = _game.value
        if (!g.isCreator || g.starting) return
        _game.update { it.copy(starting = true) }
        viewModelScope.launch {
            try {
                api.start(g.code)
            } catch (e: ArenaException) {
                snack(e.userMessage)
            } finally {
                _game.update { it.copy(starting = false) }
            }
        }
    }

    // ===================================================================== Eventos

    private fun onServerEvent(ev: ServerEvent) {
        when (ev) {
            is ServerEvent.State -> {
                val d = ev.data
                _game.update {
                    it.copy(
                        phase = if (it.phase == Phase.Connecting) Phase.Lobby else it.phase,
                        host = d.host ?: it.host,
                        players = d.players,
                        maxPlayers = if (d.maxPlayers > 0) d.maxPlayers else it.maxPlayers,
                        sessionActiveOnJoin = d.isRunning,
                    )
                }
                if (d.isFinished) fail("Esta sessão já terminou")
            }
            is ServerEvent.Lobby -> _game.update {
                it.copy(
                    phase = if (it.phase == Phase.Connecting) Phase.Lobby else it.phase,
                    host = ev.data.host ?: it.host,
                    players = ev.data.players,
                )
            }
            is ServerEvent.PlayerLeft -> _game.update { g ->
                g.copy(players = g.players.filterNot { it.name == ev.data.name })
            }
            is ServerEvent.RoundStart -> onRoundStart(ev.data)
            is ServerEvent.AnswerAck -> {
                val g = _game.value
                if (ev.data.round != null && ev.data.round != g.round?.index) return
                if (ev.data.accepted) _game.update { it.copy(answerAccepted = true, phase = if (it.phase == Phase.Round) Phase.Waiting else it.phase) }
            }
            is ServerEvent.AnswerCount -> _game.update { it.copy(answered = ev.data.answered, totalPlayers = ev.data.total) }
            is ServerEvent.CircuitScore -> {
                if (ev.data.roundIdx != null && ev.data.roundIdx != _game.value.round?.index) return
                _game.update { it.copy(circuitPoints = ev.data.points) }
            }
            is ServerEvent.RoundEnd -> onRoundEnd(ev)
            is ServerEvent.GameOver -> {
                stopRoundJobs()
                _game.update { it.copy(phase = Phase.GameOver, finalScores = ev.data.scores) }
            }
            is ServerEvent.Error -> {
                val errKey = ev.data.msg.trim().lowercase()
                val g = _game.value
                // No circuito, `progress` em trânsito podem chegar depois do prazo do servidor
                // (latência); o "round expired" daí resultante não é um erro do jogador.
                // Só é silenciado perto do fim do tempo local (margem para dessincronização de
                // relógio); antes disso continua a ser mostrado.
                if (errKey == "round expired" && g.round?.kind == RoundKind.EnergyCircuit &&
                    (g.timeUp || g.secondsLeft <= EXPIRED_GRACE_S)
                ) return
                val msg = Messages.serverError(ev.data.msg)
                if (g.phase == Phase.Connecting && errKey == "room full") {
                    fail(msg)
                } else {
                    snack(msg)
                }
            }
            ServerEvent.Pong -> Unit
        }
    }

    private fun onRoundStart(d: RoundStartData) {
        stopRoundJobs()
        val type = d.challenge.type
        val circuitParams = if (type == "energy_circuit") Protocol.circuitParams(d.challenge) else null
        val kind = when {
            type == "multiple_choice" && d.challenge.options.isNotEmpty() -> RoundKind.MultipleChoice
            type == "energy_circuit" && circuitParams != null -> RoundKind.EnergyCircuit
            else -> RoundKind.Unsupported
        }
        val timeS = if (d.timeS > 0) d.timeS else d.challenge.timeS ?: 30
        val info = RoundInfo(d.roundIdx, d.totalRounds, timeS, kind, d.challenge, circuitParams)
        roundStartedAt = SystemClock.elapsedRealtime()

        _game.update {
            it.copy(
                phase = Phase.Round,
                round = info,
                secondsLeft = timeS,
                timeUp = false,
                myAnswer = null,
                answerAccepted = false,
                answered = 0,
                totalPlayers = it.players.size,
                circuitSubmitted = false,
                circuitCompleted = false,
                circuitActivated = 0,
                circuitPoints = null,
                roundEnd = null,
                myRoundGain = null,
                sessionActiveOnJoin = false,
            )
        }
        startTimer(timeS)
        if (kind == RoundKind.EnergyCircuit) startCircuit(info)
    }

    private fun onRoundEnd(ev: ServerEvent.RoundEnd) {
        val g = _game.value
        val idx = ev.data.roundIdx
        // Descartar eventos de rondas que não a atual.
        if (g.round != null && idx != null && idx != g.round.index) return
        stopRoundJobs()
        val me = g.playerName
        val before = (if (g.scores.isNotEmpty()) g.scores else g.players).firstOrNull { it.name == me }?.score ?: 0
        val after = ev.data.scores.firstOrNull { it.name == me }?.score
        _game.update {
            it.copy(
                phase = Phase.RoundResult,
                roundEnd = ev.data,
                scores = ev.data.scores,
                myRoundGain = after?.let { a -> a - before },
                circuitActivated = engine?.activatedCount ?: it.circuitActivated,
            )
        }
        engine = null
    }

    private fun startTimer(timeS: Int) {
        val deadline = SystemClock.elapsedRealtime() + timeS * 1000L
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
                _game.update { it.copy(secondsLeft = left) }
                if (left == 0) {
                    _game.update { it.copy(timeUp = true) }
                    stopCircuitLoops()
                    break
                }
                delay(200)
            }
        }
    }

    // ===================================================================== Escolha múltipla

    fun answer(optionId: String) {
        val g = _game.value
        val round = g.round ?: return
        if (round.kind != RoundKind.MultipleChoice || g.myAnswer != null || g.timeUp) return
        if (round.challenge.options.none { it.id == optionId }) return
        _game.update { it.copy(myAnswer = optionId) } // bloqueia já novos toques
        if (!socket.send(Protocol.answer(optionId))) snack(Messages.CONNECTION_LOST)
    }

    // ===================================================================== Circuito de energia

    fun onTilt(x: Float, y: Float) {
        if (needsCalibration) {
            calibX = x; calibY = y; needsCalibration = false
        }
        tiltX = x; tiltY = y
    }

    // Inclinação simulada pelas setas de teste (só com BuildConfig.SETAS_TESTE).
    @Volatile private var manualX = 0f
    @Volatile private var manualY = 0f

    /** Setas de teste: soma uma inclinação fixa enquanto a seta está premida (0 ao largar). */
    fun manualTilt(x: Float, y: Float) { manualX = x; manualY = y }

    /** Define a inclinação atual como "neutra" (útil quando se segura o telemóvel inclinado). */
    fun recalibrate() { needsCalibration = true }

    fun setSensorMissing(missing: Boolean) = _circuit.update { it.copy(sensorMissing = missing) }

    private fun startCircuit(info: RoundInfo) {
        val params = info.circuit ?: return
        val eng = CircuitEngine(params)
        engine = eng
        needsCalibration = true
        _circuit.update { CircuitView(x = eng.x.toFloat(), y = eng.y.toFloat(), sensorMissing = it.sensorMissing) }

        // Física a ~60 Hz em Dispatchers.Default (fora da main thread).
        circuitJob = viewModelScope.launch(Dispatchers.Default) {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(16)
                val now = SystemClock.elapsedRealtime()
                val before = eng.activatedCount
                eng.step((tiltX - calibX + manualX).toDouble(), (tiltY - calibY + manualY).toDouble(), (now - last) / 1000.0, now)
                last = now
                _circuit.value = CircuitView(
                    x = eng.x.toFloat(), y = eng.y.toFloat(),
                    activeCount = eng.activatedCount,
                    holdFraction = eng.holdFraction(now),
                    completed = eng.completed,
                    sensorMissing = _circuit.value.sensorMissing,
                )
                if (eng.activatedCount != before) _game.update { it.copy(circuitActivated = eng.activatedCount) }
                if (eng.completed) {
                    finishCircuit(info, eng, now)
                    break
                }
            }
        }
        // Envio de progress a 12,5 Hz.
        progressJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(Config.PROGRESS_INTERVAL_MS)
                if (eng.completed) break
                if (_game.value.timeUp) break
                socket.send(Protocol.progress(info.index, eng.x, eng.y, eng.active, false))
            }
        }
    }

    private fun finishCircuit(info: RoundInfo, eng: CircuitEngine, now: Long) {
        progressJob?.cancel()
        if (_game.value.circuitSubmitted) return
        socket.send(Protocol.progress(info.index, eng.x, eng.y, eng.active, true))
        socket.send(
            Protocol.circuitResult(
                roundIdx = info.index,
                activated = eng.activatedCount,
                completed = true,
                elapsedMs = now - roundStartedAt,
                x = eng.x, y = eng.y,
                ts = System.currentTimeMillis(),
            )
        )
        _game.update {
            it.copy(
                circuitSubmitted = true,
                circuitCompleted = true,
                circuitActivated = eng.activatedCount,
                phase = if (it.phase == Phase.Round) Phase.Waiting else it.phase,
            )
        }
    }

    private fun stopCircuitLoops() {
        circuitJob?.cancel(); circuitJob = null
        progressJob?.cancel(); progressJob = null
    }

    private fun stopRoundJobs() {
        timerJob?.cancel(); timerJob = null
        stopCircuitLoops()
    }

    private fun stopAllJobs() {
        stopRoundJobs()
        pingJob?.cancel(); pingJob = null
    }

    private fun snack(msg: String) { _snackbar.tryEmit(msg) }

    override fun onCleared() {
        stopAllJobs()
        socket.close()
        http.dispatcher.executorService.shutdown()
    }

    private companion object {
        const val KEY_NAME = "player_name"
        const val KEY_CREATION = "creation_code"
        /** Segundos finais do circuito em que um "round expired" é tratado como latência. */
        const val EXPIRED_GRACE_S = 2
    }
}

/** Utilitário: ordena pontuações de forma estável (o servidor já as envia ordenadas). */
fun List<PlayerScore>.ranked(): List<PlayerScore> = sortedByDescending { it.score }
