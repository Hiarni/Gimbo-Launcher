package dev.hiarni.gimbo.setup

import dadb.AdbKeyPair
import dadb.AdbShellResponse
import dadb.AdbStream
import dadb.Dadb
import java.net.InetSocketAddress
import java.net.Socket

// Eine ADB-Verbindung zum Fernseher, bewusst einfacher als Dadb.create:
// - Die Wartezeit aufs „Zulassen“ ist begrenzt (Lesezeit des Sockets während des Handshakes), danach gilt eine lange
//   Lesezeit fürs Übertragen und Kompilieren.
// - Nach close() bleibt sie zu. Dadb.create würde sich still neu verbinden, und abgebrochene Einrichtungen liefen
//   unsichtbar weiter (Fire OS erlaubt nur eine ADB-Verbindung, die wäre dann belegt).
// - Fire OS 5 (Android 5.1) kennt „shell v2“ nicht: dort die alte Shell.
class TvAdb private constructor(private val socket: Socket, private val connection: AutoCloseable) : Dadb {
    @Volatile private var closed = false

    override fun open(destination: String): AdbStream {
        check(!closed) { "Verbindung geschlossen" }
        return AdbBridge.open(connection, destination)
    }

    override fun supportsFeature(feature: String): Boolean = AdbBridge.supportsFeature(connection, feature)

    override fun shell(command: String): AdbShellResponse {
        if (supportsFeature("shell_v2")) return super.shell(command)
        open("shell:$command").use { stream -> return AdbShellResponse(stream.source.readUtf8(), "", 0) }
    }

    override fun close() {
        closed = true
        runCatching { connection.close() }
        runCatching { socket.close() }
    }

    override fun toString() = "TvAdb(${socket.inetAddress?.hostAddress})"

    companion object {
        // onSocket bekommt den Socket schon während des Wartens, damit „Abbrechen“ oder „Weiter ohne die anderen“
        // ihn schließen kann
        fun connect(host: String, port: Int, keyPair: AdbKeyPair, connectMs: Int, authMs: Long, readMs: Int, onSocket: (Socket) -> Unit = {}): TvAdb {
            val socket = Socket()
            try {
                onSocket(socket)
                socket.connect(InetSocketAddress(host, port), connectMs)
                socket.soTimeout = authMs.toInt()
                val connection = AdbBridge.connect(socket, keyPair)
                socket.soTimeout = readMs
                return TvAdb(socket, connection)
            } catch (e: Throwable) {
                runCatching { socket.close() }
                throw e
            }
        }
    }
}
