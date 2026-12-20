package pt.ipt.tpsi.quizarena.data

/** Erro com mensagem já pronta a mostrar ao utilizador (português de Portugal). */
class ArenaException(val userMessage: String, cause: Throwable? = null) : Exception(userMessage, cause)

object Messages {

    /** Mensagens amigáveis para erros HTTP 4xx/5xx. */
    fun http(status: Int, context: HttpContext): String = when {
        status == 403 && context == HttpContext.CreateSession -> "Código de criação inválido"
        status == 403 -> "Operação não permitida"
        status == 404 && context == HttpContext.Levels -> "Lista de níveis indisponível"
        status == 404 && context == HttpContext.CreateSession -> "Nível inexistente ou não publicado"
        status == 404 -> "Sala inexistente"
        status == 409 && context == HttpContext.Start -> "A partida já foi iniciada"
        status == 409 -> "Pedido em conflito com o estado da sala"
        status == 410 -> "Sessão expirada"
        status == 400 && context == HttpContext.CreateSession -> "Nível inexistente ou não publicado"
        status == 422 || status == 400 -> "Pedido inválido"
        status == 429 -> "Demasiados pedidos — tenta novamente daqui a pouco"
        status in 500..599 -> "O servidor está com problemas (erro $status)"
        else -> "Erro inesperado do servidor (código $status)"
    }

    /** Tradução das mensagens `error` do WebSocket (o texto original é mostrado como fallback). */
    fun serverError(msg: String): String = when (msg.trim().lowercase()) {
        "already answered" -> "Já respondeste a esta ronda"
        "invalid option" -> "Opção inválida"
        "round expired" -> "A ronda já terminou"
        "answer required" -> "Tens de escolher uma opção"
        "room full" -> "Sala cheia"
        "room not found" -> "Sala inexistente"
        "name required" -> "Tens de indicar um nome"
        "name taken", "name already taken", "duplicate name" -> "Esse nome já está a ser usado nesta sala"
        "game finished", "session finished" -> "Esta sessão já terminou"
        "not joined" -> "Ainda não entraste na sala"
        "invalid json" -> "Mensagem inválida enviada ao servidor"
        else -> "Erro do servidor: $msg"
    }

    /** Mensagens de fecho do WebSocket com códigos aplicacionais 4xxx. */
    fun closeCode(code: Int, reason: String): String = when (code) {
        4004 -> "Sala inexistente"
        else -> if (reason.isNotBlank()) serverError(reason) else "Ligação terminada pelo servidor (código $code)"
    }

    const val NETWORK = "Sem ligação ao servidor. Verifica a tua ligação à Internet."
    const val CONNECTION_LOST = "A ligação ao servidor perdeu-se."
}

enum class HttpContext { Levels, CreateSession, Session, Start, Results }
