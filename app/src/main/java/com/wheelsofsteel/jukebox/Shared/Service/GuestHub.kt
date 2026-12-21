package com.wheelsofsteel.jukebox.Shared.Service

import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import java.util.concurrent.CopyOnWriteArraySet

/** Keeps the open guest WebSockets and pushes messages to all of them. */
class GuestHub {
    private val connections = CopyOnWriteArraySet<WebSocketSession>()
    private val tokens = java.util.concurrent.ConcurrentHashMap<WebSocketSession, String>()

    /** Registers a guest's socket with the guest's [token] (needed to send each guest their own vote). */
    fun add(connection: WebSocketSession, token: String) {
        connections.add(connection)
        tokens[connection] = token
    }

    fun remove(connection: WebSocketSession) {
        connections.remove(connection)
        tokens.remove(connection)
    }

    /** Like [broadcast], but [render] builds the text per guest from their token. */
    suspend fun broadcastPerGuest(render: (String) -> String) {
        connections.forEach { connection ->
            val token = tokens[connection] ?: return@forEach
            runCatching { connection.send(Frame.Text(render(token))) }.onFailure { remove(connection) }
        }
    }

    /** Sends [text] to every guest; a socket that fails is dropped, never blocking the others. */
    suspend fun broadcast(text: String) {
        connections.forEach { connection ->
            runCatching { connection.send(Frame.Text(text)) }.onFailure { remove(connection) }
        }
    }

    /** Tells every guest whose token is not in [valid] that they were removed, then closes their socket. */
    suspend fun kickUnknown(valid: Set<String>, kickedMessage: String) {
        connections.filter { tokens[it] !in valid }.forEach { connection ->
            runCatching { connection.send(Frame.Text(kickedMessage)) }
            runCatching { connection.close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "kicked")) }
            remove(connection)
        }
    }

    /** Closes every guest connection (the session ended). */
    suspend fun closeAll() {
        connections.forEach { runCatching { it.close(CloseReason(CloseReason.Codes.NORMAL, "session ended")) } }
        connections.clear()
        tokens.clear()
    }
}
