package pt.ipt.tpsi.quizarena.game

import pt.ipt.tpsi.quizarena.data.CircuitParams
import kotlin.math.hypot

/**
 * Lógica local do Circuito de Energia, independente de Android (testável em JVM).
 *
 * - Espaço normalizado [0,1]×[0,1], origem no canto superior esquerdo, y para baixo.
 * - A esfera move-se com a inclinação (aceleração) e tem atrito e ressalto nas paredes.
 * - Os nós são capturados pela ordem de `energy_points`; cada um exige permanência contínua
 *   de `hold_ms` dentro do raio. Sair do raio reinicia a contagem desse nó.
 * - Depois de todos os nós, a esfera tem de permanecer `hold_ms` na meta para concluir.
 */
class CircuitEngine(
    private val params: CircuitParams,
    startX: Double = 0.5,
    startY: Double = 0.5,
) {
    val holdMs: Long = params.holdMs.toLong().coerceIn(200L, 5000L)

    var x: Double = startX; private set
    var y: Double = startY; private set
    private var vx = 0.0
    private var vy = 0.0

    private val activeIds = mutableListOf<String>()
    val active: List<String> get() = activeIds.toList()
    val activatedCount: Int get() = activeIds.size

    /** Instante (ms) em que a esfera entrou no alvo atual; `null` se estiver fora. */
    private var holdStart: Long? = null

    var completed: Boolean = false; private set

    /** Índice do próximo nó a capturar (igual ao total quando falta só a meta). */
    val nextIndex: Int get() = activeIds.size
    val allNodesActive: Boolean get() = activeIds.size >= params.energyPoints.size

    /** Fração [0,1] da permanência no alvo atual (para desenhar o anel de progresso). */
    fun holdFraction(nowMs: Long): Float {
        val start = holdStart ?: return 0f
        return ((nowMs - start).toFloat() / holdMs).coerceIn(0f, 1f)
    }

    /**
     * Avança a física [dtSec] segundos com a aceleração normalizada ([ax], [ay]) em "g"
     * (≈ -1..1) e avalia capturas no instante [nowMs].
     */
    fun step(ax: Double, ay: Double, dtSec: Double, nowMs: Long) {
        if (completed) return
        val dt = dtSec.coerceIn(0.0, 0.05)

        vx = (vx + ax * ACCEL * dt) * FRICTION_PER_STEP
        vy = (vy + ay * ACCEL * dt) * FRICTION_PER_STEP
        vx = vx.coerceIn(-MAX_SPEED, MAX_SPEED)
        vy = vy.coerceIn(-MAX_SPEED, MAX_SPEED)
        x += vx * dt
        y += vy * dt

        if (x < BALL_RADIUS) { x = BALL_RADIUS; vx = -vx * BOUNCE }
        if (x > 1 - BALL_RADIUS) { x = 1 - BALL_RADIUS; vx = -vx * BOUNCE }
        if (y < BALL_RADIUS) { y = BALL_RADIUS; vy = -vy * BOUNCE }
        if (y > 1 - BALL_RADIUS) { y = 1 - BALL_RADIUS; vy = -vy * BOUNCE }

        evaluate(nowMs)
    }

    /** Coloca a esfera numa posição (usado nos testes). */
    fun placeAt(px: Double, py: Double, nowMs: Long) {
        x = px.coerceIn(0.0, 1.0); y = py.coerceIn(0.0, 1.0); vx = 0.0; vy = 0.0
        evaluate(nowMs)
    }

    private fun evaluate(nowMs: Long) {
        val (tx, ty, tr) = currentTarget() ?: return
        val inside = hypot(x - tx, y - ty) <= tr
        if (!inside) { holdStart = null; return }
        val start = holdStart ?: nowMs.also { holdStart = it }
        if (nowMs - start >= holdMs) {
            holdStart = null
            if (!allNodesActive) {
                activeIds += params.energyPoints[activeIds.size].id
            } else {
                completed = true
                vx = 0.0; vy = 0.0
            }
        }
    }

    private fun currentTarget(): Triple<Double, Double, Double>? {
        if (!allNodesActive) {
            val p = params.energyPoints[activeIds.size]
            return Triple(p.x, p.y, p.radius)
        }
        val g = params.goal ?: return null
        return Triple(g.x, g.y, g.radius)
    }

    companion object {
        /** Raio visual da esfera, em unidades normalizadas. */
        const val BALL_RADIUS = 0.035
        private const val ACCEL = 1.6          // unidades/s² por "g" de inclinação
        private const val MAX_SPEED = 1.2      // unidades/s
        private const val FRICTION_PER_STEP = 0.985
        private const val BOUNCE = 0.35
    }
}
