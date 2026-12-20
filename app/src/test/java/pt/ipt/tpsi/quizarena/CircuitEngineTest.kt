package pt.ipt.tpsi.quizarena

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.ipt.tpsi.quizarena.data.CircuitParams
import pt.ipt.tpsi.quizarena.data.EnergyPoint
import pt.ipt.tpsi.quizarena.data.Goal
import pt.ipt.tpsi.quizarena.game.CircuitEngine

class CircuitEngineTest {

    private val params = CircuitParams(
        energyPoints = listOf(
            EnergyPoint("e1", 0.25, 0.30, 0.06),
            EnergyPoint("e2", 0.70, 0.45, 0.06),
            EnergyPoint("e3", 0.40, 0.75, 0.06),
        ),
        goal = Goal(0.80, 0.85, 0.08),
        holdMs = 1000,
    )

    @Test
    fun `nó só ativa após hold_ms contínuo`() {
        val e = CircuitEngine(params)
        e.placeAt(0.25, 0.30, 0)
        e.placeAt(0.25, 0.30, 999)
        assertEquals(0, e.activatedCount)
        e.placeAt(0.25, 0.30, 1000)
        assertEquals(listOf("e1"), e.active)
    }

    @Test
    fun `sair do raio reinicia a contagem`() {
        val e = CircuitEngine(params)
        e.placeAt(0.25, 0.30, 0)
        e.placeAt(0.5, 0.5, 600)       // saiu
        e.placeAt(0.25, 0.30, 700)     // voltou: recomeça aqui
        e.placeAt(0.25, 0.30, 1600)
        assertEquals(0, e.activatedCount)
        e.placeAt(0.25, 0.30, 1700)
        assertEquals(1, e.activatedCount)
    }

    @Test
    fun `nós fora de ordem não contam`() {
        val e = CircuitEngine(params)
        e.placeAt(0.70, 0.45, 0)       // e2 antes de e1
        e.placeAt(0.70, 0.45, 5000)
        assertEquals(0, e.activatedCount)
    }

    @Test
    fun `meta só conclui depois de todos os nós`() {
        val e = CircuitEngine(params)
        e.placeAt(0.80, 0.85, 0)
        e.placeAt(0.80, 0.85, 3000)
        assertFalse(e.completed)

        var t = 10_000L
        for (p in params.energyPoints) {
            e.placeAt(p.x, p.y, t); t += 1000
            e.placeAt(p.x, p.y, t); t += 10
        }
        assertEquals(listOf("e1", "e2", "e3"), e.active)
        e.placeAt(0.80, 0.85, t)
        e.placeAt(0.80, 0.85, t + 1000)
        assertTrue(e.completed)
    }

    @Test
    fun `hold_ms é limitado ao intervalo 200-5000`() {
        assertEquals(200L, CircuitEngine(params.copy(holdMs = 10)).holdMs)
        assertEquals(5000L, CircuitEngine(params.copy(holdMs = 99_999)).holdMs)
    }

    @Test
    fun `esfera nunca sai da arena`() {
        val e = CircuitEngine(params)
        var t = 0L
        repeat(600) { e.step(1.0, 1.0, 0.016, t); t += 16 }
        assertTrue(e.x in 0.0..1.0 && e.y in 0.0..1.0)
        repeat(600) { e.step(-1.0, -1.0, 0.016, t); t += 16 }
        assertTrue(e.x in 0.0..1.0 && e.y in 0.0..1.0)
    }
}
