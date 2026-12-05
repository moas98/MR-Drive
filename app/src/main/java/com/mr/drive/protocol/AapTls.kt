package com.mr.drive.protocol

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.net.Socket
import java.security.KeyPairGenerator
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.Date
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLEngineResult
import javax.net.ssl.X509ExtendedKeyManager
import javax.net.ssl.X509TrustManager
import java.nio.ByteBuffer

/**
 * TLS client used by Android Auto. The head unit is the TLS CLIENT: ClientHello goes out inside
 * SSL_HANDSHAKE frames, and all later frames flagged ENCRYPTED carry TLS records.
 * NOTE: a self-generated client certificate is used. If a phone only accepts a certificate chained
 * to Google the handshake will fail and the Diagnostics log will say so.
 */
class AapTls {
    private class FixedKeyManager(private val key: PrivateKey, private val chain: Array<X509Certificate>) : X509ExtendedKeyManager() {
        override fun chooseClientAlias(keyType: Array<String>?, issuers: Array<Principal>?, socket: Socket?): String = "mr"
        override fun chooseEngineClientAlias(keyType: Array<String>?, issuers: Array<Principal>?, engine: SSLEngine?): String = "mr"
        override fun getClientAliases(keyType: String?, issuers: Array<Principal>?): Array<String> = arrayOf("mr")
        override fun getServerAliases(keyType: String?, issuers: Array<Principal>?): Array<String>? = null
        override fun chooseServerAlias(keyType: String?, issuers: Array<Principal>?, socket: Socket?): String? = null
        override fun getCertificateChain(alias: String?): Array<X509Certificate> = chain
        override fun getPrivateKey(alias: String?): PrivateKey = key
    }

    // The phone presents a Google-issued certificate we cannot validate; the link is a local cable/Wi-Fi session.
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
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()
        val name = X500Name("CN=MR-Drive Head Unit")
        val now = Date()
        val end = Date(now.time + 3650L * 24 * 3600 * 1000)
        val builder = JcaX509v3CertificateBuilder(name, BigInteger.valueOf(now.time), now, end, name, kp.public)
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(kp.private)
        val cert = JcaX509CertificateConverter().getCertificate(builder.build(signer))
        val ctx = SSLContext.getInstance("TLS")
        ctx.init(arrayOf(FixedKeyManager(kp.private, arrayOf(cert))), arrayOf(trustAll), null)
        engine = ctx.createSSLEngine()
        engine.useClientMode = true
        engine.enabledProtocols = arrayOf("TLSv1.2")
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
