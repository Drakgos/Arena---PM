package pt.ipt.tpsi.quizarena.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/** Configuração JSON única da app: tolerante a campos desconhecidos (requisito 3.1). */
val ArenaJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
    isLenient = true
}

/**
 * O servidor envia por vezes inteiros em formato decimal (ex.: `"time_s": 60.0`), que o
 * kotlinx.serialization recusa em campos `Int`. Converte todos os números sem parte decimal
 * para literais inteiros antes de descodificar (campos `Double` continuam a aceitá-los).
 */
internal fun normalizeNumbers(e: JsonElement): JsonElement = when (e) {
    is JsonObject -> JsonObject(e.mapValues { normalizeNumbers(it.value) })
    is JsonArray -> JsonArray(e.map { normalizeNumbers(it) })
    is JsonPrimitive -> {
        val d = if (!e.isString) e.doubleOrNull else null
        if (d != null && d == floor(d) && !d.isInfinite() && abs(d) < 1e15 && !e.content.all { it.isDigit() || it == '-' }) {
            JsonPrimitive(d.toLong())
        } else e
    }
}

/** Lê texto JSON tolerando inteiros escritos como decimais. */
internal fun parseArenaJson(text: String): JsonElement = normalizeNumbers(ArenaJson.parseToJsonElement(text))

/** Eventos recebidos do servidor, já tipados. Tipos desconhecidos são descartados. */
sealed interface ServerEvent {
    data class Lobby(val data: LobbyData) : ServerEvent
    data class State(val data: SessionInfo) : ServerEvent
    data class RoundStart(val data: RoundStartData) : ServerEvent
    data class AnswerAck(val data: AnswerAckData) : ServerEvent
    data class AnswerCount(val data: AnswerCountData) : ServerEvent
    data class CircuitScore(val data: CircuitScoreData) : ServerEvent
    data class RoundEnd(val data: RoundEndData) : ServerEvent
    data class GameOver(val data: GameOverData) : ServerEvent
    data class PlayerLeft(val data: PlayerLeftData) : ServerEvent
    data class Error(val data: ErrorData) : ServerEvent
    data object Pong : ServerEvent
}

object Protocol {

    /**
     * Converte uma mensagem de texto do WebSocket num [ServerEvent].
     * Devolve `null` para mensagens mal formadas ou de tipo desconhecido (ex.: `circuit_state`).
     */
    fun parse(text: String, onError: (Exception) -> Unit = {}): ServerEvent? = try {
        // Só o envelope é lido primeiro; a normalização dos números (que reconstrói a árvore)
        // fica para os tipos tratados, evitando o custo nas mensagens ignoradas de alta
        // frequência, como `circuit_state`.
        val env = ArenaJson.decodeFromString(Envelope.serializer(), text)
        val d by lazy { env.d?.let(::normalizeNumbers) ?: JsonObject(emptyMap()) }
        when (env.t) {
            "lobby" -> ServerEvent.Lobby(ArenaJson.decodeFromJsonElement(LobbyData.serializer(), d))
            "state" -> ServerEvent.State(ArenaJson.decodeFromJsonElement(SessionInfo.serializer(), d))
            "round_start" -> ServerEvent.RoundStart(ArenaJson.decodeFromJsonElement(RoundStartData.serializer(), d))
            "answer_ack" -> ServerEvent.AnswerAck(ArenaJson.decodeFromJsonElement(AnswerAckData.serializer(), d))
            "answer_count" -> ServerEvent.AnswerCount(ArenaJson.decodeFromJsonElement(AnswerCountData.serializer(), d))
            "circuit_score" -> ServerEvent.CircuitScore(ArenaJson.decodeFromJsonElement(CircuitScoreData.serializer(), d))
            "round_end" -> ServerEvent.RoundEnd(ArenaJson.decodeFromJsonElement(RoundEndData.serializer(), d))
            "game_over" -> ServerEvent.GameOver(ArenaJson.decodeFromJsonElement(GameOverData.serializer(), d))
            "player_left" -> ServerEvent.PlayerLeft(ArenaJson.decodeFromJsonElement(PlayerLeftData.serializer(), d))
            "error" -> ServerEvent.Error(ArenaJson.decodeFromJsonElement(ErrorData.serializer(), d))
            "pong" -> ServerEvent.Pong
            else -> null // circuit_state e tipos futuros: ignorar
        }
    } catch (e: Exception) {
        onError(e)
        null
    }

    /** Extrai os parâmetros de um desafio `energy_circuit`, ou `null` se forem inválidos. */
    fun circuitParams(challenge: Challenge): CircuitParams? = try {
        challenge.params?.let { ArenaJson.decodeFromJsonElement(CircuitParams.serializer(), it) }
            ?.takeIf { it.energyPoints.isNotEmpty() && it.goal != null }
    } catch (e: Exception) {
        null
    }

    // ----------------------------------------------------------------- saída

    fun join(name: String): String = envelope("join") { put("name", name) }

    fun answer(optionId: String): String = envelope("answer") { put("answer", optionId) }

    fun progress(roundIdx: Int, x: Double, y: Double, active: List<String>, done: Boolean): String =
        envelope("progress") {
            put("round_idx", roundIdx)
            put("x", round4(x))
            put("y", round4(y))
            putJsonArray("active") { active.forEach { add(it) } }
            put("done", done)
        }

    fun circuitResult(
        roundIdx: Int,
        activated: Int,
        completed: Boolean,
        elapsedMs: Long,
        x: Double,
        y: Double,
        ts: Long,
    ): String = envelope("circuit_result") {
        put("round_idx", roundIdx)
        put("activated", activated.coerceIn(0, 64))
        put("completed", completed)
        put("elapsed_ms", elapsedMs.coerceAtLeast(0))
        put("x", round4(x))
        put("y", round4(y))
        put("ts", ts)
    }

    fun ping(): String = envelope("ping") {}

    private inline fun envelope(type: String, crossinline data: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit): String =
        buildJsonObject {
            put("t", type)
            putJsonObject("d") { data() }
        }.toString()

    private fun round4(v: Double): Double = round(v.coerceIn(0.0, 1.0) * 10_000.0) / 10_000.0
}
