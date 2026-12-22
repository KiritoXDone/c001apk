package com.example.c001apk.compose.ui.topic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.c001apk.compose.logic.model.ProductRating
import com.example.c001apk.compose.logic.model.RatingAudience
import com.example.c001apk.compose.logic.model.RatingFilter
import com.example.c001apk.compose.logic.model.RatingPeriod
import com.example.c001apk.compose.logic.model.RatingRecord
import com.example.c001apk.compose.logic.model.RatingTrends
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.repository.ProductRatingRepository
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ProductRatingState(
    val ratings: List<ProductRating>,
    private val productId: String,
    private val repository: ProductRatingRepository,
    private val scope: CoroutineScope,
) {
    var selectedIndex by mutableIntStateOf(0)
        private set
    val selectedRating get() = ratings[selectedIndex]
    var filter by mutableStateOf(RatingFilter())
        private set
    var records by mutableStateOf(emptyList<RatingRecord>())
        private set
    var footer by mutableStateOf<FooterState>(FooterState.Success)
        private set
    var chartState by mutableStateOf<LoadingState<Map<RatingAudience, RatingTrends>>>(LoadingState.Loading)
        private set

    private var chartJob: Job? = null
    private var recordsJob: Job? = null
    private var nextPage = 1
    private var firstItem: String? = null
    private var lastItem: String? = null

    fun open() {
        if (chartJob == null) loadTrends()
        if (recordsJob == null) loadRecords()
    }

    fun selectAudience(index: Int) {
        if (index == selectedIndex) return
        selectedIndex = index
        firstItem = null
        lastItem = null
        resetRecords()
    }

    fun selectFilter(next: RatingFilter) {
        if (filter == next) return
        filter = next
        // 切换筛选项时首屏仍携带上一组游标，切换人群时则清空游标。
        resetRecords()
    }

    private fun resetRecords() {
        recordsJob?.cancel()
        records = emptyList()
        nextPage = 1
        footer = FooterState.Success
        loadRecords()
    }

    fun loadRecords() {
        if (recordsJob?.isActive == true || footer is FooterState.End) return
        footer = FooterState.Loading
        val audience = selectedRating.audience
        val requestedFilter = filter
        val page = nextPage
        val first = firstItem
        val last = lastItem
        recordsJob = scope.launch {
            val batch = try {
                withContext(Dispatchers.IO) {
                    repository.records(productId, audience, requestedFilter, page, first, last)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                footer = FooterState.Error(ApiFailures.safeMessage(e))
                return@launch
            }
            val merged = (records + batch).distinctBy { it.id }
            if (merged.size == records.size) {
                if (page == 1) {
                    firstItem = null
                    lastItem = null
                }
                footer = FooterState.End
                return@launch
            }
            if (page == 1) firstItem = batch.first().id
            lastItem = batch.last().id
            records = merged
            nextPage++
            footer = FooterState.Success
        }
    }

    val trends: RatingTrends
        get() {
            val rating = selectedRating
            val charts = (chartState as? LoadingState.Success)?.response?.get(rating.audience).orEmpty()
            return if (charts[RatingPeriod.WEEK].isNullOrEmpty() && rating.weekly.isNotEmpty()) {
                charts + (RatingPeriod.WEEK to rating.weekly)
            } else charts
        }

    fun loadTrends() {
        if (chartJob?.isActive == true) return
        chartState = LoadingState.Loading
        chartJob = scope.launch {
            chartState = try {
                LoadingState.Success(withContext(Dispatchers.IO) { repository.trends(productId) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadingState.Error(ApiFailures.safeMessage(e))
            }
        }
    }
}
