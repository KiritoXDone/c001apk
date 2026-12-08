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
    private var cachedTopicList: List<String>? = null

    // 首次查询时将黑名单加载到内存快照，消除列表分页期的 N+1 SQLite 查询与全表 LIKE 扫描。
    private suspend fun userSet(): Set<String> {
        cachedUserSet?.let { return it }
        return userCacheMutex.withLock {
            cachedUserSet?.let { return@withLock it }
            withContext(Dispatchers.IO) { userBlackListDao.loadAllData().toHashSet() }
                .also { cachedUserSet = it }
        }
    }

    private suspend fun topicList(): List<String> {
        cachedTopicList?.let { return it }
        return topicCacheMutex.withLock {
            cachedTopicList?.let { return@withLock it }
            withContext(Dispatchers.IO) { topicBlackListDao.loadAllData() }
                .also { cachedTopicList = it }
        }
    }

    fun loadAllUserListFlow(): Flow<List<StringEntity>> {
        return userBlackListDao.loadAllListFlow()
    }

    suspend fun insertUid(uid: String) {
        userBlackListDao.insert(StringEntity(uid))
        userCacheMutex.withLock {
            cachedUserSet = cachedUserSet?.let { it + uid }
        }
    }

    suspend fun insertUidList(list: List<StringEntity>) {
        userBlackListDao.insertList(list)
        userCacheMutex.withLock {
            cachedUserSet = null
        }
    }

    suspend fun checkUid(uid: String): Boolean {
        if (uid.isEmpty()) return false
        return uid in userSet()
    }

    suspend fun saveUid(uid: String) {
        if (!checkUid(uid)) {
            insertUid(uid)
        }
    }

    suspend fun deleteUid(uid: String) {
        userBlackListDao.delete(uid)
        userCacheMutex.withLock {
            cachedUserSet = cachedUserSet?.let { it - uid }
        }
    }

    suspend fun deleteAllUser() {
        userBlackListDao.deleteAll()
        userCacheMutex.withLock {
            cachedUserSet = emptySet()
        }
    }

    fun loadAllTopicListFlow(): Flow<List<StringEntity>> {
        return topicBlackListDao.loadAllListFlow()
    }

    suspend fun insertTopic(topic: String) {
        topicBlackListDao.insert(StringEntity(topic))
        topicCacheMutex.withLock {
            cachedTopicList = cachedTopicList?.let { if (topic in it) it else it + topic }
        }
    }

    suspend fun insertTopicList(list: List<StringEntity>) {
        topicBlackListDao.insertList(list)
        topicCacheMutex.withLock {
            cachedTopicList = null
        }
    }

    suspend fun checkTopic(topic: String): Boolean {
        val blocked = topicList()
        if (blocked.isEmpty()) return false
        for (item in blocked) {
            if (item.isEmpty() || topic.contains(item, ignoreCase = true)) return true
        }
        return false
    }

    suspend fun saveTopic(topic: String) {
        if (!topicBlackListDao.isExist(topic)) {
            insertTopic(topic)
        }
    }

    suspend fun deleteTopic(topic: String) {
        topicBlackListDao.delete(topic)
        topicCacheMutex.withLock {
            cachedTopicList = cachedTopicList?.filterNot { it == topic }
        }
    }

    suspend fun deleteAllTopic() {
        topicBlackListDao.deleteAll()
        topicCacheMutex.withLock {
            cachedTopicList = emptyList()
        }
    }

}
