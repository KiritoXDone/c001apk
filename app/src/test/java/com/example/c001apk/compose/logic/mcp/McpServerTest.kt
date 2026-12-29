package com.example.c001apk.compose.logic.mcp

import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class McpServerTest {
    private val token = UUID.randomUUID().toString()
    private val calls = AtomicInteger()
    private val sessionValid = AtomicBoolean(true)
    private val server = McpServer(
        reader = { name, args ->
            calls.incrementAndGet()
            McpToolResult(
                text = "$name ${args.getValue("query").jsonPrimitive.content}",
                isError = false,
                isValidBeforeWrite = sessionValid::get,
                invalidatedText = "账号已切换",
            )
        },
        initialToken = token,
    )

    @Before
    fun start() {
        val port = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
        server.start(port)
    }

    @After
    fun stop() = server.stop()

    @Test
    fun discoverySharesTheLegacyIdentityAndListsAllSupportedVersions() {
        val discovery = post("server/discover").result()
        val legacy = initialize("2025-06-18")
        assertEquals(legacy["serverInfo"], discovery.getValue("_meta").jsonObject[SERVER_INFO])
        assertEquals(legacy["capabilities"], discovery["capabilities"])
        assertEquals(legacy["instructions"], discovery["instructions"])
        assertEquals(setOf("tools"), discovery.getValue("capabilities").jsonObject.keys)
        assertEquals(VERSIONS, discovery.getValue("supportedVersions").jsonArray.map { it.jsonPrimitive.content })
        assertCacheHints(discovery)
        assertEquals(0, calls.get())
    }

    @Test
    fun legacyHandshakeStaysWithinVersionsThatSupportInitialization() {
        for (version in VERSIONS.drop(1)) {
            assertEquals(JsonPrimitive(version), initialize(version)["protocolVersion"])
        }
        for (version in listOf("2099-01-01", MODERN)) {
            assertEquals(JsonPrimitive("2025-11-25"), initialize(version)["protocolVersion"])
        }
    }

    @Test
    fun legacyClientsCanStillListAndCallToolsWithoutModernMetadata() {
        val list = post("tools/list", protocol = "2025-06-18").result()
        assertTrue("tools" in list)
        assertFalse("resultType" in list)
        val result = post("tools/call", protocol = null, params = search).result()
        assertEquals("search 手机", result.text())
        assertFalse("_meta" in result)
        assertEquals(1, calls.get())
    }

    @Test
    fun modernListAndCallWorkWithoutDiscovery() {
        val list = post("tools/list").result()
        assertTrue(list.getValue("tools").jsonArray.any { it.jsonObject["name"] == JsonPrimitive("search") })
        assertCacheHints(list)
        val result = post("tools/call", params = search).result()
        assertEquals("search 手机", result.text())
        assertEquals(1, calls.get())
        for (reply in listOf(list, result)) {
            assertEquals(JsonPrimitive("complete"), reply["resultType"])
            assertTrue(SERVER_INFO in reply.getValue("_meta").jsonObject)
        }
        assertFalse("cacheScope" in result)
    }

    @Test
    fun initializationAndPingAreLegacyMethodsOnly() {
        assertEquals(EMPTY, post("ping", protocol = "2025-11-25").result())
        for (method in listOf("ping", "initialize")) {
            assertEquals(JsonPrimitive(-32601), post(method, status = 404).error()["code"])
        }
    }

    @Test
    fun accountChangeReplacesTheModernToolResultBeforeWriting() {
        sessionValid.set(false)
        val result = post("tools/call", params = search).result()
        assertEquals(JsonPrimitive(true), result["isError"])
        assertEquals(JsonPrimitive("complete"), result["resultType"])
        assertEquals("账号已切换", result.text())
    }

    @Test
    fun mismatchedOrMissingHeadersCannotDispatchATool() {
        val edits = listOf<Request.Builder.() -> Unit>(
            { header("Mcp-Method", "tools/list") },
            { removeHeader("Mcp-Method") },
            { header("Mcp-Protocol-Version", "2025-11-25") },
            { removeHeader("Mcp-Protocol-Version") },
            { addHeader("Mcp-Protocol-Version", MODERN) },
            { header("Mcp-Name", "get_feed") },
            { removeHeader("Mcp-Name") },
            { addHeader("Mcp-Name", "search") },
            { header("Mcp-Name", "=?base64?invalid!?=") },
        )
        for (edit in edits) {
            val error = post("tools/call", params = search, status = 400, edit = edit).error()
            assertEquals(JsonPrimitive(-32020), error["code"])
        }
        assertEquals(0, calls.get())
    }

    @Test
    fun encodedToolNameIsComparedWithTheDecodedBodyName() {
        val result = post("tools/call", params = search) {
            header("Mcp-Name", "=?base64?c2VhcmNo?=")
        }.result()
        assertEquals("search 手机", result.text())
    }

    @Test
    fun protocolVersionAndClientCapabilitiesAreRequiredForModernRequests() {
        val partialMetadata = listOf(
            null,
            buildJsonObject { put(VERSION, MODERN) },
            buildJsonObject { put(CAPABILITIES, EMPTY) },
        )
        for (meta in partialMetadata) {
            val error = post("server/discover", meta = meta, status = 400).error()
            assertEquals(JsonPrimitive(-32602), error["code"])
        }
        val requiredOnly = buildJsonObject {
            put(VERSION, MODERN)
            put(CAPABILITIES, EMPTY)
        }
        assertEquals(JsonPrimitive("complete"), post("server/discover", meta = requiredOnly).result()["resultType"])
    }

    @Test
    fun notificationsHaveNoResultAndNeverExecuteTools() {
        assertEquals(EMPTY, post("notifications/initialized", protocol = null, notification = true, status = 202))
        assertEquals(EMPTY, post("tools/call", params = search, notification = true, status = 202))
        val rejected = post("tools/call", params = search, notification = true, status = 400) {
            header("Mcp-Method", "tools/list")
        }
        assertEquals(EMPTY, rejected)
        assertEquals(0, calls.get())
    }

    @Test
    fun unsupportedVersionAdvertisesTheSupportedVersions() {
        val error = post("server/discover", protocol = "2099-01-01", status = 400).error()
        assertEquals(JsonPrimitive(-32022), error["code"])
        val data = error.getValue("data").jsonObject
        assertEquals(JsonPrimitive("2099-01-01"), data["requested"])
        assertEquals(VERSIONS, data.getValue("supported").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun unknownMethodHasTheHttpStatusForEachProtocol() {
        val modern = post("unknown", status = 404).error()
        val legacy = post("unknown", protocol = "2025-11-25").error()
        assertEquals(JsonPrimitive(-32601), modern["code"])
        assertEquals(legacy["code"], modern["code"])
    }

    @Test
    fun discoveryRequiresTheCurrentToken() {
        server.updateToken(UUID.randomUUID().toString())
        val response = post("server/discover", status = 401)
        assertTrue(response.isEmpty())
        assertEquals(0, calls.get())
    }

    private fun initialize(version: String): JsonObject {
        val params = buildJsonObject {
            put("protocolVersion", version)
            put("clientInfo", CLIENT_INFO)
            put("capabilities", EMPTY)
        }
        return post("initialize", protocol = null, params = params).result()
    }

    private fun post(
        method: String,
        protocol: String? = MODERN,
        params: JsonObject = EMPTY,
        meta: JsonObject? = protocol?.takeUnless { it in VERSIONS.drop(1) }?.let { version ->
            buildJsonObject {
                put(VERSION, version)
                put(CAPABILITIES, EMPTY)
                put("io.modelcontextprotocol/clientInfo", CLIENT_INFO)
            }
        },
        notification: Boolean = false,
        status: Int = 200,
        edit: Request.Builder.() -> Unit = {},
    ): JsonObject {
        val body = buildJsonObject {
            put("jsonrpc", "2.0")
            if (!notification) put("id", "test")
            put("method", method)
            put("params", if (meta == null) params else JsonObject(params + ("_meta" to meta)))
        }
        val request = Request.Builder()
            .url("http://127.0.0.1:${server.boundPort}/mcp")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json, text/event-stream")
            .apply {
                protocol?.let { header("Mcp-Protocol-Version", it) }
                if (meta != null) {
                    header("Mcp-Method", method)
                    if (method == "tools/call") header("Mcp-Name", "search")
                }
            }
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .apply(edit)
            .build()

        return client.newCall(request).execute().use { response ->
            assertEquals(status, response.code)
            val payload = checkNotNull(response.body).string()
            if (payload.isEmpty()) return@use EMPTY
            val obj = Json.parseToJsonElement(payload).jsonObject
            assertEquals(JsonPrimitive("test"), obj["id"])
            obj
        }
    }

    private fun JsonObject.result() = getValue("result").jsonObject

    private fun JsonObject.error() = getValue("error").jsonObject

    private fun JsonObject.text() = getValue("content").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content

    private fun assertCacheHints(result: JsonObject) {
        assertEquals(JsonPrimitive(0), result["ttlMs"])
        assertEquals(JsonPrimitive("private"), result["cacheScope"])
    }

    private val search = buildJsonObject {
        put("name", "search")
        put("arguments", buildJsonObject { put("query", "手机") })
    }

    private companion object {
        const val MODERN = "2026-07-28"
        const val VERSION = "io.modelcontextprotocol/protocolVersion"
        const val CAPABILITIES = "io.modelcontextprotocol/clientCapabilities"
        const val SERVER_INFO = "io.modelcontextprotocol/serverInfo"
        val VERSIONS = listOf(MODERN, "2025-11-25", "2025-06-18", "2025-03-26")
        val EMPTY = JsonObject(emptyMap())
        val CLIENT_INFO = buildJsonObject {
            put("name", "client")
            put("version", "1")
        }
        val client = OkHttpClient()
    }
}
