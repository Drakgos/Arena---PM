package pt.ipt.tpsi.quizarena

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.ipt.tpsi.quizarena.data.ArenaJson
import pt.ipt.tpsi.quizarena.data.Level
import pt.ipt.tpsi.quizarena.data.Protocol
import pt.ipt.tpsi.quizarena.data.ServerEvent
import pt.ipt.tpsi.quizarena.data.normalizeNumbers
import pt.ipt.tpsi.quizarena.data.SessionInfo
import kotlinx.serialization.builtins.ListSerializer

class ProtocolTest {

    @Test
    fun `campos desconhecidos são ignorados`() {
        val ev = Protocol.parse("""{"t":"lobby","d":{"host":"Ana","players":[{"name":"Ana","score":0,"x":1}],"novo":true},"extra":1}""")
        ev as ServerEvent.Lobby
        assertEquals("Ana", ev.data.host)
        assertEquals(1, ev.data.players.size)
    }

    @Test
    fun `tipos desconhecidos e JSON inválido são descartados`() {
        assertNull(Protocol.parse("""{"t":"circuit_state","d":{"players":[]}}"""))
        assertNull(Protocol.parse("""{"t":"xpto","d":{}}"""))
        assertNull(Protocol.parse("não é json"))
    }

    @Test
    fun `round_start de circuito expõe parâmetros`() {
        val txt = """{"t":"round_start","d":{"round_idx":1,"total_rounds":3,"time_s":45,"challenge":{"id":"ec1","type":"energy_circuit",
            "prompt":"Ativa","description":null,"media":null,"time_s":45,"options":[],
            "params":{"energy_points":[{"id":"e1","x":0.25,"y":0.30,"radius":0.06}],"goal":{"x":0.8,"y":0.85,"radius":0.08},"hold_ms":1000},"fallback":null}}}"""
        val ev = Protocol.parse(txt) as ServerEvent.RoundStart
        val p = Protocol.circuitParams(ev.data.challenge)
        assertNotNull(p)
        assertEquals("e1", p!!.energyPoints.first().id)
        assertEquals(1000, p.holdMs)
    }

    @Test
    fun `round_end de circuito com campos nulos`() {
        val ev = Protocol.parse("""{"t":"round_end","d":{"round_idx":1,"correct_option":{"ids":[],"texts":[],"id":null,"text":null},"scores":[{"name":"Ana","score":130}]}}""")
        ev as ServerEvent.RoundEnd
        assertNull(ev.data.correctOption?.id)
        assertEquals(130, ev.data.scores.first().score)
    }

    @Test
    fun `mensagens enviadas seguem o contrato`() {
        val answer = Json.parseToJsonElement(Protocol.answer("B")).jsonObject
        assertEquals("answer", answer["t"]!!.jsonPrimitive.content)
        assertEquals("B", answer["d"]!!.jsonObject["answer"]!!.jsonPrimitive.content)

        val progress = Json.parseToJsonElement(Protocol.progress(2, 0.123456, 1.7, listOf("e1"), false)).jsonObject["d"]!!.jsonObject
        assertEquals(2, progress["round_idx"]!!.jsonPrimitive.int)
        assertEquals("0.1235", progress["x"]!!.jsonPrimitive.content)
        assertEquals("1.0", progress["y"]!!.jsonPrimitive.content) // limitado a [0,1]
        assertEquals("e1", progress["active"]!!.jsonArray.first().jsonPrimitive.content)

        val result = Json.parseToJsonElement(Protocol.circuitResult(2, 3, true, 17400, 0.81, 0.79, 1L)).jsonObject["d"]!!.jsonObject
        assertEquals(3, result["activated"]!!.jsonPrimitive.int)
        assertTrue(result["completed"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun `níveis aceitam title ou name`() {
        val levels = ArenaJson.decodeFromString(
            ListSerializer(Level.serializer()),
            """[{"id":"basics","title":"Fundamentos","kind":"normal","status":"published","rounds":3,"tags":[]},
                {"id":"geral_01","name":"Cultura Geral","rounds_count":5}]""",
        )
        assertEquals("Fundamentos", levels[0].displayName)
        assertEquals(3, levels[0].totalRounds)
        assertEquals("Cultura Geral", levels[1].displayName)
        assertEquals(5, levels[1].totalRounds)
    }

    @Test
    fun `sessão do servidor real sem player_count e com estado running`() {
        val info = ArenaJson.decodeFromString(
            SessionInfo.serializer(),
            """{"code":"H2WV5","level_id":"sensors","mode":"test","status":"running",
                "players":[{"name":"Ana","connected":true,"score":0},{"name":"Bruno","connected":true,"score":0}],"max_players":40}""",
        )
        assertEquals(2, info.effectivePlayerCount)
        assertTrue(info.isRunning)
    }

    @Test
    fun `pong sem campo d é aceite`() {
        assertEquals(ServerEvent.Pong, Protocol.parse("""{"t":"pong"}"""))
    }

    @Test
    fun `round_start real do servidor é lido`() {
        val txt = """{"t":"round_start","d":{"round_idx":0,"total_rounds":3,"time_s":60,"challenge":{"id":"q_ff726989-fca7-4c","type":"energy_circuit","prompt":"Circuito de energia","media":null,"time_s":60,"options":[],"params":{"energy_points":[{"id":"e1","x":0.15,"y":0.2,"radius":0.06},{"id":"e2","x":0.5,"y":0.55,"radius":0.06},{"id":"e3","x":0.28,"y":0.82,"radius":0.06}],"goal":{"x":0.85,"y":0.8,"radius":0.12},"hold_ms":1000,"scoring":{"points_per_orb":10,"completion_bonus":100,"arrival_bonus":20,"max_time_s":60}},"fallback":null,"description":"Mundo 1"}}}"""
        val ev = Protocol.parse(txt)
        assertNotNull("round_start foi descartado", ev)
        ev as ServerEvent.RoundStart
        assertNotNull(Protocol.circuitParams(ev.data.challenge))
    }

    @Test
    fun `inteiros em formato decimal são aceites`() {
        val ev = Protocol.parse("""{"t":"round_start","d":{"round_idx":0.0,"total_rounds":3,"time_s":60.0,"challenge":{"id":"q","type":"multiple_choice","prompt":"P","time_s":30.0,"options":[{"id":"A","text":"x"}]}}}""")
        ev as ServerEvent.RoundStart
        assertEquals(60, ev.data.timeS)
        val end = Protocol.parse("""{"t":"round_end","d":{"round_idx":1,"scores":[{"name":"Ana","score":10.0}]}}""") as ServerEvent.RoundEnd
        assertEquals(10, end.data.scores.first().score)
        val prog = Protocol.parse("""{"t":"round_start","d":{"round_idx":1,"time_s":45,"challenge":{"type":"energy_circuit","params":{"energy_points":[{"id":"e1","x":1.0,"y":0.5,"radius":0.06}],"goal":{"x":0.8,"y":0.85,"radius":0.08}}}}}""") as ServerEvent.RoundStart
        assertEquals(1.0, Protocol.circuitParams(prog.data.challenge)!!.energyPoints.first().x, 0.0)
    }

    @Test
    fun `hold_ms decimal é aceite`() {
        val ev = Protocol.parse("""{"t":"round_start","d":{"round_idx":0,"time_s":45,"challenge":{"type":"energy_circuit","params":{"energy_points":[{"id":"e1","x":0.2,"y":0.3,"radius":0.06}],"goal":{"x":0.8,"y":0.85,"radius":0.08},"hold_ms":1000.0}}}}""") as ServerEvent.RoundStart
        assertEquals(1000, Protocol.circuitParams(ev.data.challenge)!!.holdMs)
    }

    @Test
    fun `strings numéricas e inteiros enormes não são convertidos`() {
        val err = Protocol.parse("""{"t":"error","d":{"msg":"60.0"}}""") as ServerEvent.Error
        assertEquals("60.0", err.data.msg)
        val big = normalizeNumbers(ArenaJson.parseToJsonElement("""{"a":1.0E16,"b":"60.0","c":3.0,"d":0.5}""")).jsonObject
        assertEquals("1.0E16", big["a"]!!.jsonPrimitive.content)
        assertTrue(big["b"]!!.jsonPrimitive.isString)
        assertEquals("60.0", big["b"]!!.jsonPrimitive.content)
        assertEquals("3", big["c"]!!.jsonPrimitive.content)
        assertEquals("0.5", big["d"]!!.jsonPrimitive.content)
    }
}
