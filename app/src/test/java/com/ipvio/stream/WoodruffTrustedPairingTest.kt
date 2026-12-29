package com.ipvio.stream

import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import org.junit.Test
import org.junit.Assert.*
import com.ipvio.stream.WoodruffTrustedPairing.Companion.toHex

class WoodruffTrustedPairingTest {
    @Test fun acceptsKnownP256PointAndRejectsInvalidPoints() {
        var saved: String? = null
        val t = WoodruffTrustedPairing({ saved }, { saved = it; true })
        t.allowEnrollment()
        assertEquals(WoodruffTrustedPairing.Enrollment.INVALID_KEY, t.enrollResult("04" + "00".repeat(64)))
        val generator = "046b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
            "4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"
        assertEquals(WoodruffTrustedPairing.Enrollment.OK, t.enrollResult(generator))
        assertTrue(t.hasKey())
    }

    @Test fun trustRequiresLocalConsentAndPersistsAcrossRestart() {
        val kp = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val p = (kp.public as ECPublicKey).w
        fun coord(n: java.math.BigInteger) = n.toString(16).padStart(64, '0')
        val key = "04" + coord(p.affineX) + coord(p.affineY)
        var saved: String? = null
        var now = 1000L
        fun instance() = WoodruffTrustedPairing({ saved }, { saved = it; true }, { now })
        var trust = instance()
        assertFalse(trust.enroll(key))
        assertNull(trust.challenge())
        trust.allowEnrollment()
        assertTrue(trust.enroll(key))
        assertFalse(trust.enroll(key))
        trust = instance()
        assertTrue(trust.hasKey())
        fun signed(endpoint: String, args: Map<String, String> = emptyMap()): Map<String, String> {
            val nonce = trust.challenge()!!
            val sig = Signature.getInstance("SHA256withECDSA").apply {
                initSign(kp.private)
                update(WoodruffTrustedPairing.message(nonce, endpoint, args))
            }.sign().toHex()
            return args + mapOf("wr_nonce" to nonce, "wr_sig" to sig)
        }
        val q = signed("search", mapOf("q" to "é 猫"))
        assertFalse(trust.verify("search", q + ("q" to "different")))
        assertFalse(trust.verify("play", q))
        assertTrue(trust.verify("search", q))
        assertFalse(trust.verify("search", q))
        assertFalse(trust.verify("backup", signed("backup")))
        assertFalse(trust.verify("state", signed("state") + ("code" to "1234")))
        val expired = signed("state")
        now += 60_001
        assertFalse(trust.verify("state", expired))
        val beforeForget = signed("state")
        assertTrue(trust.forget())
        assertFalse(trust.verify("state", beforeForget))
        assertNull(instance().challenge())
    }
}
