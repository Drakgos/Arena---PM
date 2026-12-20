package pt.ipt.tpsi.quizarena.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import pt.ipt.tpsi.quizarena.Config
import java.io.IOException

/**
 * Cliente da API HTTP. Todos os pedidos correm em [Dispatchers.IO] (fora da main thread)
 * e convertem erros em [ArenaException] com mensagens em português. Sem retentativas automáticas.
 */
class ApiClient(private val http: OkHttpClient) {

    private val jsonType = "application/json".toMediaType()

    suspend fun levels(): List<Level> =
        call(get("/levels"), ListSerializer(Level.serializer()), HttpContext.Levels)

    suspend fun createSession(levelId: String, creationCode: String?): SessionInfo {
        val body = ArenaJson.encodeToString(
            CreateSessionRequest.serializer(),
            CreateSessionRequest(levelId, creationCode?.trim()?.takeIf { it.isNotEmpty() }),
        )
        return call(post("/sessions", body), SessionInfo.serializer(), HttpContext.CreateSession)
    }

    suspend fun session(code: String): SessionInfo =
        call(get("/sessions/$code"), SessionInfo.serializer(), HttpContext.Session)

    suspend fun start(code: String): StartResponse =
        call(post("/sessions/$code/start", "{}"), StartResponse.serializer(), HttpContext.Start)

    suspend fun results(code: String): ResultsResponse =
        call(get("/sessions/$code/results"), ResultsResponse.serializer(), HttpContext.Results)

    private fun get(path: String) = Request.Builder()
        .url(Config.API_BASE + path)
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .get()
        .build()

    private fun post(path: String, body: String) = Request.Builder()
        .url(Config.API_BASE + path)
        .header("Accept", "application/json")
        .post(body.toRequestBody(jsonType))
        .build()

    private suspend fun <T> call(request: Request, serializer: KSerializer<T>, ctx: HttpContext): T =
        withContext(Dispatchers.IO) {
            try {
                http.newCall(request).execute().use { response ->
                    val text = response.body.string()
                    if (!response.isSuccessful) throw ArenaException(Messages.http(response.code, ctx))
                    try {
                        ArenaJson.decodeFromJsonElement(serializer, parseArenaJson(text))
                    } catch (e: Exception) {
                        throw ArenaException("Resposta inesperada do servidor", e)
                    }
                }
            } catch (e: ArenaException) {
                throw e
            } catch (e: IOException) {
                throw ArenaException(Messages.NETWORK, e)
            }
        }
}
