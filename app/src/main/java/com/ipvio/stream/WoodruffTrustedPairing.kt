package com.ipvio.stream

import java.math.BigInteger
import java.security.KeyFactory
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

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
    enum class Enrollment { OK, APPROVAL_REQUIRED, INVALID_KEY, SAVE_FAILED }
    @Synchronized fun enroll(key: String): Boolean = enrollResult(key) == Enrollment.OK
    @Synchronized fun enrollResult(key: String): Enrollment {
        if (!enrollmentAllowed()) return Enrollment.APPROVAL_REQUIRED
        if (publicKey(key) == null) return Enrollment.INVALID_KEY
        if (!runCatching { write(key) }.getOrDefault(false)) return Enrollment.SAVE_FAILED
        pending.clear()
        allowUntil = null
        return Enrollment.OK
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
            // Fire OS 6 / Android API 25 providers may not implement EC AlgorithmParameters
            // or accept explicit ECPublicKeySpec. Import the standard named-curve SPKI instead.
            val prime = BigInteger("ffffffff00000001000000000000000000000000ffffffffffffffffffffffff", 16)
            val curveB = BigInteger("5ac635d8aa3a93e7b3ebbd55769886bc651d06b0cc53b0f63bce3c3e27d2604b", 16)
            val x = BigInteger(1, b.copyOfRange(1, 33))
            val y = BigInteger(1, b.copyOfRange(33, 65))
            if (x >= prime || y >= prime || y.multiply(y).mod(prime) !=
                x.multiply(x).multiply(x).subtract(x.multiply(BigInteger.valueOf(3))).add(curveB).mod(prime)) return null
            val spkiPrefix = fromHex("3059301306072a8648ce3d020106082a8648ce3d030107034200", 26, 26) ?: return null
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(spkiPrefix + b))
        }.getOrNull()
    }
}
