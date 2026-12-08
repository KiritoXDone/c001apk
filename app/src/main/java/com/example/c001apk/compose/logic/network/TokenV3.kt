package com.example.c001apk.compose.logic.network

import java.security.MessageDigest
import java.util.Base64
import org.mindrot.jbcrypt.BCrypt

/**
 * Protocol compatibility from coolapk-desktop (MIT), through TG-Twilight; see THIRD_PARTY_PORTS.md.
 */
object TokenV3 {
    private val lookup =
        Base64.getDecoder()
            .decode(
                "VFRCVU9GUXNRMEVsTFVNa1dERWpRU0VzVXlFbUxETkFVeTFEUEZZdUl5MGlNVU01SXpCVUpGY3RNeWtoTVVRMUpTMURPU1V4TXpoUUxWTXdWMDBzSXloU01UUXNXVEZEUkZFd1EwUlZNU1FrVVMwaktTTXRKRGhZTFZRa1VqRXpLU1FzTTBCVkxUUXdVaTAwTlNNc00yQlhMVk1sSkMxRE5GbE5MQ1EwV1RFekxTUXhRMEVoTEVNbElqRXpLRmN3TXowbExpTkVWekVqUFNZdU5Ea2tMRk13Vml4VEtGa3RRemhYTEZNc1dDNGpMU1l0VTJCVFRUQTBMRkV1TXpoVExqTWhJakZETUZNc0kwQlZMQ1FrVUN3ekpTSXNJekJTTUVNOFVDeEVMU0l0STJCUUxVUW9VeTBqTEZNc0l5VWtNRlF3VmswdFJDeFlNVE1sSkM0ME5TRXdVMFJRTEZNaElpMGtOU013VTJCUUxqTmdVeXdqT0ZFc05DeFRMRU13V0N4VUxTRXRJeVJUTEROQkl5MDBKRlpOTVVNc1VEQkVKRmd0TkMwa0xEUWtXQzFETUZNeFJDa2pMVk0wVml4VE1GZ3hJeTBtTFZNeEpTMHpKRlF4TTJCUUxTUTRXVEJETUZNdUkwVWhUU3d6UEZndFJEQlJNRE5FVVMwak9GWXVKRGtsTVNRMFV6QXpOU013UkRra01UTWtWU3hVTUZRdFJDeFlNVE5GSXl4RUxGWXNJelVoTGlRMFYwMHhOQ3hWTENNMFZ5NHpKRlV4TkN4VExGUTRWeTRqWUZZeEpEVWpMVU13VXpGRFBGSXNNMEVsTERNc1ZEQTBPU011TkNrbUxFUWtWaXhFTVNKTkxUTW9VaXd6TEZjdFUwUlFMaVF3VlRGREpTVXdVeWtqTVVNaEl5MHpJU1VzSTBFak1UTXdVUzFVTkZjeFJERWxMVVF0SlM0a05GSXNJemhaVFRCVFlGRXdReVJZTFNNbElTNDBMRmdzVkRSWkxVUW9XVEJEUUZZdFJDeFdMak5FVkRCRE1Ga3RORFVsTEZRNFZTMVVKRmd3TXpSV0xEUTRVVTB3UXkwbUxVUTRXUzFUTVNNc1V5VWlNVU5BVVN4VUxGWXVJMFJVTGlNc1dERkVMRk14STJCUUxWTTBXUzRrT0Zjd00wUlhMVk1vV0MwaktGRXhMQ00wVml4VE5GQXRSRFJXTFVRbEpDMVRKRkF3TkN4Z1lB",
            )
    private val decoder = Base64.getDecoder()
    private val encoder = Base64.getEncoder()
    private val noPadEncoder = encoder.withoutPadding()
    private val segmentCache = arrayOfNulls<String>(100)
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private const val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private data class CachedToken(
        val device: String,
        val appCode: Int,
        val timestamp: Long,
        val token: String,
    )

    @Volatile
    private var cachedDeviceMd5: Pair<String, String>? = null

    @Volatile
    private var cachedToken: CachedToken? = null

    private fun md5(value: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val b = bytes[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[b ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[b and 0x0F]
        }
        return String(chars)
    }

    private fun deviceMd5(device: String): String {
        cachedDeviceMd5?.let { (cachedDevice, hash) ->
            if (cachedDevice == device) return hash
        }
        val hash = md5(device)
        cachedDeviceMd5 = device to hash
        return hash
    }

    private fun segmentFor(slot: Int): String {
        segmentCache[slot]?.let { return it }
        val index = slot * 4 + 0x80
        val decoded = String(decoder.decode(lookup.copyOfRange(index, index + 0x80)), Charsets.UTF_8)
        segmentCache[slot] = decoded
        return decoded
    }

    private fun isValidSalt(salt: String): Boolean {
        if (salt.length != 22) return false
        for (i in 0 until 22) {
            val c = salt[i]
            val valid =
                (c in 'a'..'z') || (c in 'A'..'Z') || (c in '0'..'9') || c == '.' || c == '/'
            if (!valid) return false
        }
        return true
    }

    private fun base64(value: String) =
        noPadEncoder.encodeToString(value.toByteArray(Charsets.UTF_8))

    fun create(
        device: String,
        appCode: Int = 2604201,
        timestamp: Long = System.currentTimeMillis() / 1000,
    ): String {
        cachedToken?.let { cached ->
            if (cached.timestamp == timestamp && cached.appCode == appCode && cached.device == device) {
                return cached.token
            }
        }
        val hashedDevice = deviceMd5(device)
        for (offset in 0..15) {
            val time = timestamp + offset
            val segment = segmentFor(Math.floorMod(time + appCode, 100))
            val plain = "com.coolapk.market&$segment&$hashedDevice&$time&$appCode"
            val password = md5(encoder.encodeToString(plain.toByteArray(Charsets.UTF_8)))
            val source = base64("${time.toString(16)}/${md5(plain)}").take(22)
            val salt =
                source.take(21) + alphabet[Math.floorMod(alphabet.indexOf(source[21]) - 5, 64)]
            if (!isValidSalt(salt)) continue
            val hash = BCrypt.hashpw(password, "\$2a\$04\$$salt").replaceRange(0, 3, "\$2y")
            val token = "v3${base64(hash)}"
            cachedToken = CachedToken(device, appCode, timestamp, token)
            return token
        }
        error("无法生成请求签名，请检查系统时间")
    }
}
