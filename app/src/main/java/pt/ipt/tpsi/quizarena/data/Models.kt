package pt.ipt.tpsi.quizarena.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// ---------------------------------------------------------------------------
// HTTP
// ---------------------------------------------------------------------------

/**
 * Nível público. O enunciado documenta `name`/`rounds_count`, mas o servidor em produção
 * devolve `title`/`rounds`; aceitamos ambos e ignoramos o resto.
 */
@Serializable
data class Level(
    val id: String,
    val name: String? = null,
    val title: String? = null,
    val description: String? = null,
    @SerialName("rounds_count") val roundsCount: Int? = null,
    val rounds: Int? = null,
) {
    val displayName: String get() = title?.takeIf { it.isNotBlank() } ?: name?.takeIf { it.isNotBlank() } ?: id
    val totalRounds: Int? get() = roundsCount ?: rounds
}

@Serializable
data class CreateSessionRequest(
    @SerialName("level_id") val levelId: String,
    val code: String? = null,
)

@Serializable
data class PlayerScore(
    val name: String = "",
    val score: Int = 0,
)

@Serializable
data class SessionInfo(
    val code: String = "",
    @SerialName("level_id") val levelId: String? = null,
    val mode: String? = null,
    val status: String? = null,
    /** Ausente em `GET /api/sessions/{code}` no servidor real: usar [effectivePlayerCount]. */
    @SerialName("player_count") val playerCount: Int? = null,
    @SerialName("max_players") val maxPlayers: Int = 0,
    @SerialName("current_round") val currentRound: Int = 0,
    val host: String? = null,
    val players: List<PlayerScore> = emptyList(),
) {
    val effectivePlayerCount: Int get() = playerCount ?: players.size

    /** O enunciado fala em `active`; o servidor real usa `running`. */
    val isRunning: Boolean get() = status == "active" || status == "running"
    val isFinished: Boolean get() = status == "finished" || status == "ended" || status == "closed"
}

@Serializable
data class StartResponse(
    val ok: Boolean = false,
    val status: String? = null,
)

@Serializable
data class ResultsResponse(
    val code: String = "",
    val status: String? = null,
    val scores: List<PlayerScore> = emptyList(),
)

// ---------------------------------------------------------------------------
// WebSocket — envelope {"t": ..., "d": {...}}
// ---------------------------------------------------------------------------

@Serializable
data class Envelope(
    val t: String,
    val d: JsonElement? = null,
)

@Serializable
data class LobbyData(
    val host: String? = null,
    val players: List<PlayerScore> = emptyList(),
)

@Serializable
data class ChallengeOption(
    val id: String,
    val text: String = "",
)

@Serializable
data class Challenge(
    val id: String = "",
    val type: String = "",
    val prompt: String = "",
    val description: String? = null,
    @SerialName("time_s") val timeS: Int? = null,
    val options: List<ChallengeOption> = emptyList(),
    /** Livre por tipo de ronda: em multiple_choice é ignorado; em energy_circuit vira [CircuitParams]. */
    val params: JsonElement? = null,
)

@Serializable
data class RoundStartData(
    @SerialName("round_idx") val roundIdx: Int,
    @SerialName("total_rounds") val totalRounds: Int = 0,
    @SerialName("time_s") val timeS: Int = 0,
    val challenge: Challenge = Challenge(),
)

@Serializable
data class EnergyPoint(
    val id: String,
    val x: Double,
    val y: Double,
    val radius: Double = 0.06,
)

@Serializable
data class Goal(
    val x: Double,
    val y: Double,
    val radius: Double = 0.08,
)

@Serializable
data class CircuitParams(
    @SerialName("energy_points") val energyPoints: List<EnergyPoint> = emptyList(),
    val goal: Goal? = null,
    @SerialName("hold_ms") val holdMs: Int = 1000,
)

@Serializable
data class AnswerAckData(
    val accepted: Boolean = false,
    val round: Int? = null,
)

@Serializable
data class AnswerCountData(
    val answered: Int = 0,
    val total: Int = 0,
)

@Serializable
data class CircuitScoreData(
    @SerialName("round_idx") val roundIdx: Int? = null,
    val points: Int = 0,
)

@Serializable
data class CorrectOption(
    val ids: List<String> = emptyList(),
    val texts: List<String> = emptyList(),
    val id: String? = null,
    val text: String? = null,
)

@Serializable
data class RoundEndData(
    @SerialName("round_idx") val roundIdx: Int? = null,
    @SerialName("correct_option") val correctOption: CorrectOption? = null,
    val scores: List<PlayerScore> = emptyList(),
)

@Serializable
data class GameOverData(
    val scores: List<PlayerScore> = emptyList(),
)

@Serializable
data class PlayerLeftData(
    val name: String = "",
    @SerialName("player_count") val playerCount: Int = 0,
)

@Serializable
data class ErrorData(
    val msg: String = "",
)
