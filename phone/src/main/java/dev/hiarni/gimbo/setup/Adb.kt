package dev.hiarni.gimbo.setup

import android.content.Context
import android.util.Base64
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File
import java.math.BigInteger
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Der ADB-Schlüssel entsteht einmal in der App; mit „Immer zulassen“ fragt der Fernseher nur beim ersten Verbinden
object Adb {
    const val PORT = 5555
    private const val BITS = 2048

    // Bleibt für die ganze Einrichtung offen: ohne „Immer zulassen“ fragte jede neue Verbindung wieder.
    // Danach 90 s je Befehl; lange Schritte verlängern das selbst (TvAdb.slow).
    fun connect(context: Context, host: String, authMs: Long, onSocket: (Socket) -> Unit = {}): Dadb {
        val (key, pub) = keys(context)
        return TvAdb.connect(host, PORT, AdbKeyPair(key, pub), connectMs = 4_000, authMs = authMs, readMs = 90_000, onSocket = onSocket)
    }

    // Eigene IPv4-Adressen im Heimnetz (WLAN oder Kabel)
    fun ownAddresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.name.startsWith("rmnet") && !it.name.startsWith("ccmni") && !it.name.startsWith("tun") }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter { it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
    }.getOrDefault(emptyList())

    // Geräte im eigenen Netz (/24) mit offenem ADB-Port, ohne das eigene
    fun scan(): List<String> {
        val own = ownAddresses()
        val nets = own.map { it.substringBeforeLast('.') }.distinct()
        if (nets.isEmpty()) return emptyList()
        val pool = Executors.newFixedThreadPool(64)
        val found = java.util.Collections.synchronizedList(ArrayList<String>())
        for (net in nets) for (i in 1..254) {
            val ip = "$net.$i"
            if (ip in own) continue
            pool.execute {
                runCatching { Socket().use { it.connect(InetSocketAddress(ip, PORT), 800) }; found += ip }
            }
        }
        pool.shutdown()
        pool.awaitTermination(30, TimeUnit.SECONDS)
        return found.distinct().sortedBy { it.substringAfterLast('.').toIntOrNull() ?: 0 }
    }

    fun reachable(ip: String): Boolean = runCatching { Socket().use { it.connect(InetSocketAddress(ip, PORT), 2_000) }; true }.getOrDefault(false)

    // Eigener Schlüsselcode statt AdbKeyPair.generate: der nutzt java.util.Base64 (erst ab Android 8)
    @Synchronized
    private fun keys(context: Context): Pair<PrivateKey, ByteArray> {
        val dir = File(context.filesDir, "adb").apply { mkdirs() }
        val priv = File(dir, "adbkey")
        if (!priv.exists()) priv.writeBytes(KeyPairGenerator.getInstance("RSA").apply { initialize(BITS) }.genKeyPair().private.encoded)
        // Beschädigter Schlüssel (sehr selten): neu anlegen, am Fernseher wird dann einmal neu gefragt
        val rsa = KeyFactory.getInstance("RSA")
        val privateKey = runCatching { rsa.generatePrivate(PKCS8EncodedKeySpec(priv.readBytes())) }
            .getOrElse { check(priv.delete()); return keys(context) }
        // Öffentlichen Teil immer berechnen statt speichern: eine halb geschriebene Datei könnte kein Fernseher zulassen
        val name = "gimbo-setup@" + android.os.Build.MODEL.replace(' ', '-')
        val pub = Base64.encodeToString(adbPublicKey(publicOf(privateKey)), Base64.NO_WRAP) + " " + name + "\u0000" // ADB erwartet ein abschließendes 0-Byte
        return privateKey to pub.toByteArray()
    }

    internal fun publicOf(key: PrivateKey): RSAPublicKey = (key as RSAPrivateCrtKey).let {
        KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(it.modulus, it.publicExponent)) as RSAPublicKey
    }

    // RSAPublicKey-Struktur von ADB (wie adb_host_auth.c): Länge, n0inv, Modulus und R² als Little-Endian-Wörter, Exponent
    internal fun adbPublicKey(key: RSAPublicKey): ByteArray {
        val words = BITS / 32
        val r32 = BigInteger.ZERO.setBit(32)
        var n = key.modulus
        val r = BigInteger.ZERO.setBit(words * 32)
        var rr = r.modPow(BigInteger.valueOf(2), n)
        val n0inv = n.remainder(r32).modInverse(r32)
        val myN = IntArray(words)
        val myRr = IntArray(words)
        for (i in 0 until words) {
            var res = rr.divideAndRemainder(r32)
            rr = res[0]
            myRr[i] = res[1].toInt()
            res = n.divideAndRemainder(r32)
            n = res[0]
            myN[i] = res[1].toInt()
        }
        val buf = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(words)
        buf.putInt(n0inv.negate().toInt())
        myN.forEach { buf.putInt(it) }
        myRr.forEach { buf.putInt(it) }
        buf.putInt(key.publicExponent.toInt())
        return buf.array()
    }
}
