package com.mr.drive.protocol

import android.content.Context
import com.mr.drive.R
import java.io.ByteArrayOutputStream
import java.net.Socket
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyStore
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLEngineResult
import javax.net.ssl.X509ExtendedKeyManager
import javax.net.ssl.X509KeyManager
import javax.net.ssl.X509TrustManager

/**
 * TLS client used by Android Auto. The head unit is the TLS CLIENT: ClientHello goes out inside
 * SSL_HANDSHAKE frames, and all later frames flagged ENCRYPTED carry TLS records.
 *
 * Certificate: res/raw/cert and res/raw/privkey are Google's own published Android Auto
 * reference head-unit certificate (subject "Google-Android-Reference", issued by "Google
 * Automotive Link"), the same pair the open-source Android Auto head-unit community has used
 * for years, going back to Michael Reid's original "headunit" project. A freshly
 * self-generated certificate is refused by the phone with "communication error 7"; this one
 * is the credential Android Auto's client side is built to accept from a non-OEM-certified
 * receiver. It is not a secret extracted from any commercial product.
 */
class AapTls(context: Context) {
    private class SingleKeyManager(cert: X509Certificate, key: PrivateKey) : X509ExtendedKeyManager() {
        private val delegate: X509KeyManager
        init {
            val ks = KeyStore.getInstance(KeyStore.getDefaultType())
            ks.load(null)
            ks.setKeyEntry(ALIAS, key, charArrayOf(), arrayOf(cert))
            val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            kmf.init(ks, charArrayOf())
            delegate = kmf.keyManagers[0] as X509KeyManager
        }
        override fun getClientAliases(keyType: String?, issuers: Array<out Principal>?) = delegate.getClientAliases(keyType, issuers)
        override fun getServerAliases(keyType: String?, issuers: Array<out Principal>?) = delegate.getServerAliases(keyType, issuers)
        override fun chooseServerAlias(keyType: String?, issuers: Array<out Principal>?, socket: Socket?) = delegate.chooseServerAlias(keyType, issuers, socket)
        override fun getCertificateChain(alias: String?): Array<X509Certificate> = delegate.getCertificateChain(alias)
        override fun getPrivateKey(alias: String?): PrivateKey = delegate.getPrivateKey(alias)
        override fun chooseClientAlias(keyType: Array<out String>?, issuers: Array<out Principal>?, socket: Socket?) = ALIAS
        override fun chooseEngineClientAlias(keyType: Array<out String>?, issuers: Array<out Principal>?, engine: SSLEngine?) = ALIAS
        companion object { const val ALIAS = "mr-drive-aa" }
    }

    // The phone presents a Google-issued certificate we have no independent way to validate;
    // the link is a local cable/Wi-Fi session, same trust model every community head unit uses.
    private val trustAll = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private val engine: SSLEngine
    private var pending = ByteArray(0)
    @Volatile var done = false
        private set

    init {
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(context.resources.openRawResource(R.raw.cert)) as X509Certificate
        val pem = context.resources.openRawResource(R.raw.privkey).bufferedReader().use { it.readText() }
            .replace("\n", "").replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "")
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(android.util.Base64.decode(pem, android.util.Base64.DEFAULT)))

        val ctx = SSLContext.getInstance("TLS")
        ctx.init(arrayOf(SingleKeyManager(cert, key)), arrayOf(trustAll), null)
        engine = ctx.createSSLEngine()
        engine.useClientMode = true
        // Forcing exactly one TLS version can itself break the handshake on some Android TLS
        // providers; let the platform negotiate among whatever it actually supports.
        engine.enabledProtocols = engine.supportedProtocols.filter { it.startsWith("TLSv1") }.toTypedArray()
    }

    fun start(): ByteArray {
        engine.beginHandshake()
        return drive(ByteArray(0))
    }

    fun onHandshakeData(data: ByteArray): ByteArray = drive(data)

    private fun drive(incoming: ByteArray): ByteArray {
        pending += incoming
        val out = ByteArrayOutputStream()
        val app = ByteBuffer.allocate(engine.session.applicationBufferSize)
        while (true) {
            when (engine.handshakeStatus) {
                SSLEngineResult.HandshakeStatus.NEED_TASK -> {
                    var t = engine.delegatedTask
                    while (t != null) { t.run(); t = engine.delegatedTask }
                }
                SSLEngineResult.HandshakeStatus.NEED_WRAP -> {
                    val net = ByteBuffer.allocate(engine.session.packetBufferSize)
                    val r = engine.wrap(ByteBuffer.allocate(0), net)
                    net.flip()
                    val b = ByteArray(net.remaining()); net.get(b); out.write(b)
                    if (r.handshakeStatus == SSLEngineResult.HandshakeStatus.FINISHED) done = true
                    if (r.status == SSLEngineResult.Status.CLOSED) return out.toByteArray()
                }
                SSLEngineResult.HandshakeStatus.NEED_UNWRAP -> {
                    if (pending.isEmpty()) return out.toByteArray()
                    val inBuf = ByteBuffer.wrap(pending)
                    app.clear()
                    val r = engine.unwrap(inBuf, app)
                    pending = pending.copyOfRange(inBuf.position(), pending.size)
                    if (r.handshakeStatus == SSLEngineResult.HandshakeStatus.FINISHED) done = true
                    if (r.status == SSLEngineResult.Status.BUFFER_UNDERFLOW) return out.toByteArray()
                    if (r.status == SSLEngineResult.Status.CLOSED) return out.toByteArray()
                }
                else -> return out.toByteArray()
            }
        }
    }

    fun encrypt(plain: ByteArray): ByteArray {
        val net = ByteBuffer.allocate(maxOf(plain.size + 1024, engine.session.packetBufferSize))
        engine.wrap(ByteBuffer.wrap(plain), net)
        net.flip()
        val b = ByteArray(net.remaining()); net.get(b)
        return b
    }

    fun decrypt(cipher: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val inBuf = ByteBuffer.wrap(cipher)
        val app = ByteBuffer.allocate(maxOf(cipher.size + 1024, engine.session.applicationBufferSize))
        while (inBuf.hasRemaining()) {
            app.clear()
            val r = engine.unwrap(inBuf, app)
            app.flip()
            val b = ByteArray(app.remaining()); app.get(b); out.write(b)
            if (r.status != SSLEngineResult.Status.OK) break
        }
        return out.toByteArray()
    }
}
