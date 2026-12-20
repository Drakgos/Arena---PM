package pt.ipt.tpsi.quizarena

/** Endereços oficiais do servidor do Quiz Arena (secção 2.1 do enunciado). */
object Config {
    const val HOST = "quiz-arena.pmonteiro.ovh"
    const val API_BASE = "http://$HOST/api"

    /** O código da sala vai SEMPRE na query string, nunca no caminho. */
    fun playerSocketUrl(code: String) = "ws://$HOST/ws/player?code=$code"

    /** Cadência das mensagens `progress`: 80 ms ≈ 12,5 Hz (dentro do intervalo 10–15 Hz). */
    const val PROGRESS_INTERVAL_MS = 80L

    /** Intervalo do keep-alive opcional (`ping`). */
    const val PING_INTERVAL_MS = 20_000L

    const val ROOM_CODE_LENGTH = 5
    const val MAX_NAME_LENGTH = 20
}
