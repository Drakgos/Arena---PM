package pt.ipt.tpsi.quizarena.game

import pt.ipt.tpsi.quizarena.data.Challenge
import pt.ipt.tpsi.quizarena.data.CircuitParams
import pt.ipt.tpsi.quizarena.data.Level
import pt.ipt.tpsi.quizarena.data.PlayerScore
import pt.ipt.tpsi.quizarena.data.RoundEndData

enum class Phase { Entry, Connecting, Lobby, Round, Waiting, RoundResult, GameOver, Error }

data class EntryState(
    val levels: List<Level> = emptyList(),
    val levelsLoading: Boolean = false,
    val levelsError: String? = null,
    val busy: Boolean = false,
)

enum class RoundKind { MultipleChoice, EnergyCircuit, Unsupported }

data class RoundInfo(
    val index: Int,
    val total: Int,
    val timeS: Int,
    val kind: RoundKind,
    val challenge: Challenge,
    val circuit: CircuitParams? = null,
)

data class GameState(
    val phase: Phase = Phase.Entry,
    val code: String = "",
    val levelName: String? = null,
    val playerName: String = "",
    val isCreator: Boolean = false,
    val host: String? = null,
    val players: List<PlayerScore> = emptyList(),
    val maxPlayers: Int = 0,
    val sessionActiveOnJoin: Boolean = false,
    val starting: Boolean = false,

    val round: RoundInfo? = null,
    val secondsLeft: Int = 0,
    val timeUp: Boolean = false,
    val myAnswer: String? = null,
    val answerAccepted: Boolean = false,
    val answered: Int = 0,
    val totalPlayers: Int = 0,
    val circuitSubmitted: Boolean = false,
    val circuitCompleted: Boolean = false,
    val circuitActivated: Int = 0,
    val circuitPoints: Int? = null,

    val roundEnd: RoundEndData? = null,
    val myRoundGain: Int? = null,
    val scores: List<PlayerScore> = emptyList(),
    val finalScores: List<PlayerScore> = emptyList(),

    val errorMessage: String? = null,
)

/** Estado de alta frequência do circuito (separado para não recompor o ecrã inteiro). */
data class CircuitView(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val activeCount: Int = 0,
    val holdFraction: Float = 0f,
    val completed: Boolean = false,
    val sensorMissing: Boolean = false,
)
