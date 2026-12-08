package com.example.c001apk.compose.logic.follow

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.state.LoadingState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** TG-Twilight's per-user merge semantics, implemented for native coroutines (AGPL-3.0). */
class LocalFollowPager internal constructor(
    sources: List<Source>,
) {
    internal class Source(
        val authorUid: String? = null,
        val fetch: suspend (Int, String?) -> LoadingState<List<HomeFeedResponse.Data>>,
    )

    constructor(
        uids: List<String>,
        fetch: suspend (String, Int, String?) -> LoadingState<List<HomeFeedResponse.Data>>,
    ) : this(uids.distinct().map { uid -> Source(uid) { page, last -> fetch(uid, page, last) } })

    private class Cursor(val source: Source) {
        var page = 1
        var last: String? = null
        var ended = false
        val buffer = ArrayDeque<HomeFeedResponse.Data>()
        val seen = mutableSetOf<String>()
    }

    private val cursors = sources.map(::Cursor)
    private val seen = mutableSetOf<String>()
    var warning: String? = null
        private set

    var failedSources = 0
        private set

    val isEnd
        get() = cursors.all { it.ended && it.buffer.isEmpty() }

    suspend fun next(limit: Int = 20): List<HomeFeedResponse.Data> = coroutineScope {
        val output = mutableListOf<HomeFeedResponse.Data>()
        val skipped = mutableSetOf<Cursor>()
        var failures = 0
        var deferred = 0
        warning = null
        while (output.size < limit) {
            val pending = cursors.filter { !it.ended && it.buffer.isEmpty() && it !in skipped }
            for (batch in pending.chunked(4)) {
                val results =
                    batch
                        .map { cursor ->
                            async {
                                repeat(3) {
                                    when (val state = cursor.source.fetch(cursor.page, cursor.last)) {
                                        is LoadingState.Error -> return@async cursor to 1
                                        LoadingState.Empty -> {
                                            cursor.ended = true
                                            return@async cursor to 0
                                        }
                                        is LoadingState.Success -> {
                                            val items = state.response
                                            cursor.ended = items.any {
                                                it.entityTemplate == "noMoreDataCard"
                                            }
                                            val feeds = items.filter {
                                                it.entityType == "feed" &&
                                                    !it.id.isNullOrBlank() &&
                                                    (cursor.source.authorUid == null || it.uid == cursor.source.authorUid)
                                            }
                                            cursor.last = items.lastOrNull { !it.id.isNullOrBlank() }?.id ?: cursor.last
                                            cursor.page++
                                            cursor.buffer.addAll(
                                                feeds.filter { cursor.seen.add(it.id!!) },
                                            )
                                            cursor.buffer.sortByDescending { it.dateline ?: 0L }
                                            if (cursor.buffer.isNotEmpty() || cursor.ended)
                                                return@async cursor to 0
                                        }
                                        else -> return@async cursor to 1
                                    }
                                }
                                cursor to 2
                            }
                        }
                        .awaitAll()
                for ((cursor, result) in results) when (result) {
                    1 -> {
                        failures++
                        skipped.add(cursor)
                    }
                    2 -> {
                        deferred++
                        skipped.add(cursor)
                    }
                }
            }
            var bestCursor: Cursor? = null
            var bestDateline = Long.MIN_VALUE
            for (candidate in cursors) {
                if (candidate.buffer.isEmpty()) continue
                val dateline = candidate.buffer.first().dateline ?: 0L
                if (bestCursor == null || dateline > bestDateline) {
                    bestCursor = candidate
                    bestDateline = dateline
                }
            }
            val cursor = bestCursor ?: break
            val item = cursor.buffer.removeFirst()
            if (seen.add(item.id!!)) output.add(item)
        }
        failedSources = failures
        warning =
            when {
                failures > 0 -> "$failures feeds could not be loaded"
                deferred > 0 -> "Some content was filtered"
                else -> null
            }
        output
    }
}
