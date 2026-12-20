package pt.ipt.tpsi.quizarena.data

import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import pt.ipt.tpsi.quizarena.Config

/** Acontecimentos do canal WebSocket do jogador. */
sealed interface SocketEvent {
    data object Open : SocketEvent
    data class Message(val event: ServerEvent) : SocketEvent
    data class Closed(val code: Int, val reason: String) : SocketEvent
    data class Failure(val error: Throwable) : SocketEvent
}

/**
 * Canal `/ws/player?code={CODE}`. Ao abrir envia imediatamente `join` com o nome do jogador.
 * O OkHttp trata a leitura e escrita nas suas próprias threads; o resultado é exposto como Flow.
 */
class GameSocket(private val http: OkHttpClient) {

    @Volatile private var socket: WebSocket? = null
    @Volatile private var closedByUs = false

    fun connect(code: String, playerName: String): Flow<SocketEvent> = callbackFlow {
        closedByUs = false
        val request = Request.Builder().url(Config.playerSocketUrl(code)).build()
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(Protocol.join(playerName))
                trySendBlocking(SocketEvent.Open)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val ev = Protocol.parse(text) { e -> Log.w(TAG, "Mensagem ignorada (${e.javaClass.simpleName}: ${e.message}): ${text.take(200)}") }
                ev?.let { trySendBlocking(SocketEvent.Message(it)) }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!closedByUs) trySendBlocking(SocketEvent.Closed(code, reason))
                channel.close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!closedByUs) trySendBlocking(SocketEvent.Failure(t))
                channel.close()
            }
        }
        val ws = http.newWebSocket(request, listener)
        socket = ws
        // Se quem recolhe o Flow desaparecer (ex.: ViewModel destruído), fecha de forma limpa.
        awaitClose {
            closedByUs = true
            ws.close(1000, "bye")
        }
    }

    /** Envia uma mensagem já serializada. Devolve `false` se o socket não estiver disponível. */
    fun send(text: String): Boolean = socket?.send(text) ?: false

    /** Fecho voluntário com o código padrão 1000. */
    fun close() {
        closedByUs = true
        socket?.close(1000, "bye")
        socket = null
    }

    private companion object {
        const val TAG = "QuizArena"
    }
}
