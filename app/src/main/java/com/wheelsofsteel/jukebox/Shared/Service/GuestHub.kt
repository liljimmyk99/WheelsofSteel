package com.wheelsofsteel.jukebox.Shared.Service

import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import java.util.concurrent.CopyOnWriteArraySet

/** Keeps the open guest WebSockets and pushes messages to all of them. */
class GuestHub {
    private val connections = CopyOnWriteArraySet<WebSocketSession>()

    fun add(connection: WebSocketSession) = connections.add(connection)

    fun remove(connection: WebSocketSession) = connections.remove(connection)

    /** Sends [text] to every guest; a socket that fails is dropped, never blocking the others. */
    suspend fun broadcast(text: String) {
        connections.forEach { connection ->
            runCatching { connection.send(Frame.Text(text)) }.onFailure { connections.remove(connection) }
        }
    }

    /** Closes every guest connection (the session ended). */
    suspend fun closeAll() {
        connections.forEach { runCatching { it.close(CloseReason(CloseReason.Codes.NORMAL, "session ended")) } }
        connections.clear()
    }
}
