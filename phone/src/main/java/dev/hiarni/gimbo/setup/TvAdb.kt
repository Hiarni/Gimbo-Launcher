package dev.hiarni.gimbo.setup

import dadb.AdbKeyPair
import dadb.AdbShellResponse
import dadb.AdbStream
import dadb.Dadb
import dadb.SyncResult
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

// Bewusst einfacher als Dadb.create:
// - begrenzte Wartezeit aufs „Zulassen“ (Socket-Lesezeit im Handshake), danach lange Lesezeit fürs Übertragen
// - nach close() bleibt sie zu: Dadb.create verbände still neu und belegte die einzige ADB-Verbindung, die Fire OS erlaubt
// - Fire OS 5 (Android 5.1) kennt „shell v2“ nicht: dort die alte Shell
// - der erste Fehler schließt die Verbindung, damit weitere Befehle sofort scheitern statt je die volle Lesezeit zu warten
class TvAdb private constructor(private val socket: Socket, private val connection: AutoCloseable, private val readMs: Int) : Dadb {
    @Volatile private var closed = false

    // Eigene Adresse dieser Verbindung: die erreicht der Fernseher sicher (für die Übertragung per nc)
    val localAddress: String? get() = socket.localAddress?.hostAddress

    // Für lange Schritte (Installieren, Kompilieren, Übertragen) gilt eine lange Lesezeit, sonst eine kurze
    fun <T> slow(block: () -> T): T {
        runCatching { socket.soTimeout = SLOW_MS }
        try {
            return block()
        } finally {
            runCatching { socket.soTimeout = readMs }
        }
    }

    private inline fun <T> guard(block: () -> T): T {
        check(!closed) { "Verbindung geschlossen" }
        try {
            return block()
        } catch (e: Exception) {
            close()
            throw e
        }
    }

    override fun open(destination: String): AdbStream = guard { AdbBridge.open(connection, destination) }

    override fun supportsFeature(feature: String): Boolean = AdbBridge.supportsFeature(connection, feature)

    override fun shell(command: String): AdbShellResponse = guard {
        if (supportsFeature("shell_v2")) super.shell(command)
        else AdbBridge.open(connection, "shell:$command").use { stream -> AdbShellResponse(stream.source.readUtf8(), "", 0) }
    }

    override fun push(src: File, remotePath: String, mode: Int, lastModifiedMs: Long): SyncResult =
        guard { super.push(src, remotePath, mode, lastModifiedMs) }

    override fun close() {
        closed = true
        runCatching { connection.close() }
        runCatching { socket.close() }
    }

    override fun toString() = "TvAdb(${socket.inetAddress?.hostAddress})"

    companion object {
        private const val SLOW_MS = 20 * 60_000

        // Socket schon während des Wartens herausgeben, damit „Abbrechen“ oder „Weiter ohne die anderen“ ihn schließen kann
        fun connect(host: String, port: Int, keyPair: AdbKeyPair, connectMs: Int, authMs: Long, readMs: Int, onSocket: (Socket) -> Unit = {}): TvAdb {
            val socket = Socket()
            try {
                onSocket(socket)
                socket.connect(InetSocketAddress(host, port), connectMs)
                socket.soTimeout = authMs.toInt()
                val connection = AdbBridge.connect(socket, keyPair)
                socket.soTimeout = readMs
                return TvAdb(socket, connection, readMs)
            } catch (e: Throwable) {
                runCatching { socket.close() }
                throw e
            }
        }
    }
}
