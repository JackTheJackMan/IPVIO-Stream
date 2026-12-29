package com.ipvio.stream

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec

/** Local TV identity: only its public key is stored here. PIN routes remain unchanged. */
internal class WoodruffTrustedPairing(
    private val read: () -> String?,
    private val write: (String?) -> Boolean,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private val random = SecureRandom()
    private val pending = LinkedHashMap<String, Long>()
    private var allowUntil: Long? = null

    @Synchronized fun hasKey(): Boolean = read()?.let { publicKey(it) != null } == true
    @Synchronized fun allowEnrollment() { allowUntil = clock() + 120_000 }
    @Synchronized fun enrollmentAllowed(): Boolean = allowUntil?.let { clock() < it } == true
    @Synchronized fun enroll(key: String): Boolean {
        if (!enrollmentAllowed() || publicKey(key) == null || !write(key)) return false
        pending.clear()
        allowUntil = null
        return true
    }
    @Synchronized fun forget(): Boolean {
        if (!write(null)) return false
        pending.clear()
        allowUntil = null
        return true
    }
    @Synchronized fun challenge(): String? {
        if (!hasKey()) return null
        val now = clock()
        pending.entries.removeAll { it.value <= now }
        while (pending.size >= 128) pending.remove(pending.keys.first())
        val nonce = ByteArray(32).also(random::nextBytes).toHex()
        pending[nonce] = now + 60_000
        return nonce
    }
    @Synchronized fun verify(endpoint: String, query: Map<String, String>): Boolean {
        if (endpoint !in permitted || "code" in query) return false
        val nonce = query["wr_nonce"] ?: return false
        val until = pending[nonce] ?: return false
        if (clock() >= until) { pending.remove(nonce); return false }
        val sig = query["wr_sig"]?.let { fromHex(it, 8, 80) } ?: return false
        val key = read()?.let(::publicKey) ?: return false
        val ok = runCatching {
            Signature.getInstance("SHA256withECDSA").apply {
                initVerify(key)
                update(message(nonce, endpoint, query - "wr_nonce" - "wr_sig"))
            }.verify(sig)
        }.getOrDefault(false)
        if (ok) pending.remove(nonce)
        return ok
    }

    companion object {
        private val permitted = setOf("state", "search", "prog", "sport", "eps", "play", "swatch")
        internal fun message(nonce: String, endpoint: String, params: Map<String, String>): ByteArray =
            buildString {
                append("woodruff-ipvio-v1\n").append(nonce).append('\n').append(endpoint).append('\n')
                for ((k, v) in params.toSortedMap()) {
                    append(k.toByteArray(Charsets.UTF_8).size).append(':').append(k)
                    append(v.toByteArray(Charsets.UTF_8).size).append(':').append(v)
                }
            }.toByteArray(Charsets.UTF_8)
        internal fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it.toInt() and 255) }
        private fun fromHex(s: String, min: Int, max: Int): ByteArray? {
            if (s.length % 2 != 0 || s.length / 2 !in min..max || s.any { it !in '0'..'9' && it !in 'a'..'f' }) return null
            return ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        }
        private fun publicKey(s: String): PublicKey? = runCatching {
            val b = fromHex(s, 65, 65) ?: return null
            if (b[0] != 4.toByte()) return null
            val params = AlgorithmParameters.getInstance("EC").apply { init(ECGenParameterSpec("secp256r1")) }
                .getParameterSpec(java.security.spec.ECParameterSpec::class.java)
            val point = ECPoint(BigInteger(1, b.copyOfRange(1, 33)), BigInteger(1, b.copyOfRange(33, 65)))
            // Validate the point even on providers that accept malformed public keys.
            val p = (params.curve.field as java.security.spec.ECFieldFp).p
            val x = point.affineX; val y = point.affineY
            if (x >= p || y >= p || y.multiply(y).mod(p) !=
                x.multiply(x).multiply(x).add(params.curve.a.multiply(x)).add(params.curve.b).mod(p)) return null
            KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point, params))
        }.getOrNull()
    }
}
