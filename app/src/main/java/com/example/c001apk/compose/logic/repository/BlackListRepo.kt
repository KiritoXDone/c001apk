package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.di.TopicBlackList
import com.example.c001apk.compose.di.UserBlackList
import com.example.c001apk.compose.logic.dao.StringEntityDao
import com.example.c001apk.compose.logic.model.StringEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class BlackListRepo @Inject constructor(
    @param:UserBlackList
    private val userBlackListDao: StringEntityDao,
    @param:TopicBlackList
    private val topicBlackListDao: StringEntityDao,
) {
    private val userCacheMutex = Mutex()
    private val topicCacheMutex = Mutex()

    @Volatile
    private var cachedUserSet: Set<String>? = null

    @Volatile
    private var cachedHasTopics: Boolean? = null

    // 首次查询时将用户黑名单加载到内存快照；所有写入与失效共用同一互斥锁，避免并发失步。
    private suspend fun userSet(): Set<String> {
        cachedUserSet?.let { return it }
        return userCacheMutex.withLock {
            cachedUserSet?.let { return@withLock it }
            withContext(Dispatchers.IO) { userBlackListDao.loadAllData().toHashSet() }
                .also { cachedUserSet = it }
        }
    }

    private suspend fun hasBlockedTopics(): Boolean {
        cachedHasTopics?.let { return it }
        return topicCacheMutex.withLock {
            cachedHasTopics?.let { return@withLock it }
            withContext(Dispatchers.IO) { topicBlackListDao.loadAllData().isNotEmpty() }
                .also { cachedHasTopics = it }
        }
    }

    fun loadAllUserListFlow(): Flow<List<StringEntity>> {
        return userBlackListDao.loadAllListFlow()
    }

    suspend fun insertUid(uid: String) {
        userCacheMutex.withLock {
            try {
                userBlackListDao.insert(StringEntity(uid))
            } finally {
                cachedUserSet = null
            }
        }
    }

    suspend fun insertUidList(list: List<StringEntity>) {
        userCacheMutex.withLock {
            try {
                userBlackListDao.insertList(list)
            } finally {
                cachedUserSet = null
            }
        }
    }

    suspend fun checkUid(uid: String): Boolean {
        if (uid.isEmpty()) return false
        return uid in userSet()
    }

    suspend fun saveUid(uid: String) {
        userCacheMutex.withLock {
            try {
                if (!userBlackListDao.isExist(uid)) {
                    userBlackListDao.insert(StringEntity(uid))
                }
            } finally {
                cachedUserSet = null
            }
        }
    }

    suspend fun deleteUid(uid: String) {
        userCacheMutex.withLock {
            try {
                userBlackListDao.delete(uid)
            } finally {
                cachedUserSet = null
            }
        }
    }

    suspend fun deleteAllUser() {
        userCacheMutex.withLock {
            try {
                userBlackListDao.deleteAll()
            } finally {
                cachedUserSet = null
            }
        }
    }

    fun loadAllTopicListFlow(): Flow<List<StringEntity>> {
        return topicBlackListDao.loadAllListFlow()
    }

    suspend fun insertTopic(topic: String) {
        topicCacheMutex.withLock {
            try {
                topicBlackListDao.insert(StringEntity(topic))
            } finally {
                cachedHasTopics = null
            }
        }
    }

    suspend fun insertTopicList(list: List<StringEntity>) {
        topicCacheMutex.withLock {
            try {
                topicBlackListDao.insertList(list)
            } finally {
                cachedHasTopics = null
            }
        }
    }

    suspend fun checkTopic(topic: String): Boolean {
        // 无屏蔽话题时直接短路；非空时继续交由 SQLite LIKE 保持通配符与大小写语义一致。
        if (!hasBlockedTopics()) return false
        return withContext(Dispatchers.IO) {
            topicBlackListDao.isContain(topic)
        }
    }

    suspend fun saveTopic(topic: String) {
        topicCacheMutex.withLock {
            try {
                if (!topicBlackListDao.isExist(topic)) {
                    topicBlackListDao.insert(StringEntity(topic))
                }
            } finally {
                cachedHasTopics = null
            }
        }
    }

    suspend fun deleteTopic(topic: String) {
        topicCacheMutex.withLock {
            try {
                topicBlackListDao.delete(topic)
            } finally {
                cachedHasTopics = null
            }
        }
    }

    suspend fun deleteAllTopic() {
        topicCacheMutex.withLock {
            try {
                topicBlackListDao.deleteAll()
            } finally {
                cachedHasTopics = null
            }
        }
    }

}
