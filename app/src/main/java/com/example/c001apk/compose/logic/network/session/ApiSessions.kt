package com.example.c001apk.compose.logic.network.session

import android.content.Context
import com.example.c001apk.compose.util.CookieUtil
import com.google.gson.Gson

object ApiSessions {
    private data class CachedIdentity(
        val revision: Long,
        val device: String,
        val isLogin: Boolean,
        val uid: String,
        val token: String,
        val identity: ApiSessionStore.Identity,
    )

    private val identityGson = Gson()

    @Volatile
    private var cachedIdentity: CachedIdentity? = null

    lateinit var store: ApiSessionStore
        private set

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val preferences by lazy {
            appContext.getSharedPreferences("coolapk_api_session", Context.MODE_PRIVATE)
        }
        store =
            ApiSessionStore(
                read = { preferences.getString("state", null) },
                write = { preferences.edit().putString("state", it).apply() },
                active = {
                    val account = CookieUtil.accountSession
                    val device = CookieUtil.xAppDevice
                    val cached = cachedIdentity
                    if (
                        cached != null &&
                            cached.revision == account.revision &&
                            cached.device == device &&
                            cached.isLogin == account.isLogin &&
                            cached.uid == account.uid &&
                            cached.token == account.token
                    ) {
                        cached.identity
                    } else {
                        val identity =
                            ApiSessionStore.Identity(
                                account.revision,
                                ApiSessionStore.digest(
                                    identityGson.toJson(
                                        listOf(
                                            device,
                                            account.isLogin,
                                            account.uid,
                                            account.token,
                                        ),
                                    ),
                                ),
                            )
                        cachedIdentity =
                            CachedIdentity(
                                revision = account.revision,
                                device = device,
                                isLogin = account.isLogin,
                                uid = account.uid,
                                token = account.token,
                                identity = identity,
                            )
                        identity
                    }
                },
            )
    }

    fun clear() {
        if (::store.isInitialized) store.clear()
    }
}
