package com.example.c001apk.compose.logic.network.session

import com.example.c001apk.compose.util.CoolapkRequestPolicy
import com.google.gson.Gson
import java.security.MessageDigest
import java.util.UUID
import okhttp3.Cookie
import okhttp3.HttpUrl

/**
 * Scoped SESSID and accepted validation persistence; semantics ported from TG-Twilight (AGPL-3.0).
 */
class ApiSessionStore(
    read: () -> String?,
    private val write: (String?) -> Unit,
    private val active: () -> Identity,
    private val now: () -> Long = System::currentTimeMillis,
) {
    data class Identity(val generation: Long, val hash: String)

    data class Context(val identity: Identity, val revision: Long)

    @androidx.annotation.Keep
    private data class Session(
        val identity: String,
        val value: String,
        val domain: String,
        val hostOnly: Boolean,
        val path: String,
        val expires: Long,
    )

    @androidx.annotation.Keep
    private data class Validation(
        val identity: String,
        val session: String,
        val proof: String,
        val expires: Long,
        val process: String,
        val generation: Long,
    )

    @androidx.annotation.Keep
    private data class State(val session: Session? = null, val validation: Validation? = null)

    private val readState = read
    private var loaded = false
    private var state = State()
    private var revision = 0L
    private val process = UUID.randomUUID().toString()

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        state = runCatching { sharedGson.fromJson(readState(), State::class.java) }.getOrNull() ?: State()
    }

    private fun session(identity: Identity) =
        state.session?.takeIf { it.identity == identity.hash && it.expires > now() }

    private fun hashFor(identity: Identity) = digest(session(identity)?.value.orEmpty())

    @Synchronized
    fun capture(): Context {
        ensureLoaded()
        return Context(active(), revision)
    }

    @Synchronized
    fun hash(): String {
        ensureLoaded()
        return hashFor(active())
    }

    @Synchronized
    fun cookieFor(url: HttpUrl): String {
        if (!CoolapkRequestPolicy.isApi(url)) return ""
        ensureLoaded()
        val record = session(active()) ?: return ""
        if (record.hostOnly && record.domain != url.host) return ""
        if (record.domain != url.host && record.domain != "coolapk.com") return ""
        if (
            url.encodedPath != record.path &&
                !url.encodedPath.startsWith(record.path.trimEnd('/') + "/")
        )
            return ""
        return "SESSID=${record.value}"
    }

    @Synchronized
    fun validation(): String? {
        ensureLoaded()
        val currentValidation = state.validation ?: return null
        val currentIdentity = active()
        return currentValidation
            .takeIf {
                it.identity == currentIdentity.hash &&
                    it.session == hashFor(currentIdentity) &&
                    it.expires > now() &&
                    (it.process != process || it.generation == currentIdentity.generation)
            }
            ?.proof
    }

    @Synchronized
    fun save(url: HttpUrl, headers: List<String>, context: Context): String? {
        if (!CoolapkRequestPolicy.isApi(url)) return null
        ensureLoaded()
        val currentIdentity = active()
        if (context.revision != revision || context.identity != currentIdentity) return null
        for (header in headers) {
            val cookie = Cookie.parse(url, header) ?: continue
            if (
                cookie.name != "SESSID" ||
                    (cookie.domain != url.host && cookie.domain != "coolapk.com") ||
                    cookie.path.length > 256
            )
                continue
            val currentTime = now()
            if (cookie.value.isEmpty() || cookie.expiresAt <= currentTime) {
                clear()
                return null
            }
            if (!SESSID_VALUE_REGEX.matches(cookie.value)) continue
            val oldHash = hashFor(currentIdentity)
            state =
                state.copy(
                    session =
                        Session(
                            context.identity.hash,
                            cookie.value,
                            cookie.domain,
                            cookie.hostOnly,
                            cookie.path,
                            minOf(cookie.expiresAt, currentTime + 7 * 86400000L),
                        ),
                )
            val newHash = digest(cookie.value)
            if (oldHash != newHash) state = state.copy(validation = null)
            revision++
            persist()
            return newHash
        }
        return hashFor(currentIdentity)
    }

    @Synchronized
    fun acceptValidation(proof: String, context: Context, acceptedSession: String) {
        ensureLoaded()
        val currentIdentity = active()
        if (context.identity != currentIdentity || acceptedSession != hashFor(currentIdentity)) return
        state =
            state.copy(
                validation =
                    Validation(
                        currentIdentity.hash,
                        acceptedSession,
                        proof,
                        now() + 86400000L,
                        process,
                        currentIdentity.generation,
                    ),
            )
        persist()
    }

    @Synchronized
    fun clearValidation() {
        ensureLoaded()
        state = state.copy(validation = null)
        persist()
    }

    @Synchronized
    fun clear() {
        loaded = true
        revision++
        state = State()
        persist()
    }

    private fun persist() {
        runCatching { write(sharedGson.toJson(state)) }
    }

    companion object {
        private val sharedGson = Gson()
        private val SESSID_VALUE_REGEX = Regex("^[A-Za-z0-9,._~%+/-]{1,512}$")
        private val HEX_CHARS = "0123456789abcdef".toCharArray()

        fun digest(value: String): String {
            val bytes =
                MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            val chars = CharArray(bytes.size * 2)
            for (i in bytes.indices) {
                val b = bytes[i].toInt() and 0xFF
                chars[i * 2] = HEX_CHARS[b ushr 4]
                chars[i * 2 + 1] = HEX_CHARS[b and 0x0F]
            }
            return String(chars)
        }
    }
}
