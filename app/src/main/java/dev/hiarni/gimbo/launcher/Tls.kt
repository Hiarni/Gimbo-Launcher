package dev.hiarni.gimbo.launcher

import android.content.Context
import android.util.Log
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

// Ältere Fire TVs (Fire OS 5 = Android 5.1) kennen manche heutigen Wurzelzertifikate nicht, etwa das von
// Let's Encrypt (Wetter von Open-Meteo, Update-Downloads von GitHub). Gimbo bringt die nötigen Wurzeln in
// assets/certs mit. Geprüft wird zuerst wie immer gegen die Zertifikate des Systems; nur wenn das scheitert,
// zusätzlich gegen die mitgebrachten. Unsichere Verbindungen werden dadurch nicht erlaubt.
// Mitgebracht: ISRG Root X1, X2 (selbst Android 11 fehlt X2) und die neuen Let's-Encrypt-Stufen YE/YR (als
// quer signierte Zertifikate, sie dienen nur als Anker), Sectigo E46/R46, USERTrust RSA/ECC, DigiCert Global Root G2.
// Bei einer eigenen network_security_config mit Pins müsste der Wrapper auf X509ExtendedTrustManager umgestellt werden.
object Tls {
    private const val TAG = "GimboTls"
    @Volatile private var installed = false

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        installed = true
        runCatching {
            val system = trustManager(null)
            val bundled = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
            val factory = CertificateFactory.getInstance("X.509")
            val assets = context.assets
            assets.list("certs").orEmpty().filter { it.endsWith(".pem") }.forEach { name ->
                assets.open("certs/$name").use { input ->
                    bundled.setCertificateEntry(name, factory.generateCertificate(input))
                }
            }
            val extra = trustManager(bundled)
            val combined = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
                    system.checkClientTrusted(chain, authType)

                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                    try {
                        system.checkServerTrusted(chain, authType)
                    } catch (e: CertificateException) {
                        extra.checkServerTrusted(chain, authType)
                    }
                }

                override fun getAcceptedIssuers(): Array<X509Certificate> = system.acceptedIssuers + extra.acceptedIssuers
            }
            val ssl = SSLContext.getInstance("TLS").apply { init(null, arrayOf(combined), null) }
            HttpsURLConnection.setDefaultSSLSocketFactory(ssl.socketFactory)
        }.onFailure { Log.w(TAG, "Zusätzliche Zertifikate nicht geladen: ${it.message}") }
    }

    private fun trustManager(store: KeyStore?): X509TrustManager {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(store)
        return tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
    }
}

// App-Start: läuft vor jeder Activity, jedem Dienst und Empfänger
class GimboApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        Tls.install(this)
    }
}
