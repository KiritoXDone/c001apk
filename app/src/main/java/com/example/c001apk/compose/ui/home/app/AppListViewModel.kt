package com.example.c001apk.compose.ui.home.app

import android.content.pm.ApplicationInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.c001apk.compose.c001Application
import com.example.c001apk.compose.logic.model.AppItem
import com.example.c001apk.compose.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Created by bggRGjQaUbCoE on 2024/6/9
 */
class AppListViewModel : ViewModel() {

    var appList by mutableStateOf<List<AppItem>>(emptyList())
        private set
    var isRefreshing by mutableStateOf(false)
        private set

    init {
        refresh()
    }

    fun refresh() {
        if (isRefreshing) return
        isRefreshing = true
        viewModelScope.launch {
            try {
                appList = withContext(Dispatchers.IO) {
                    val pm = c001Application.packageManager
                    pm.getInstalledPackages(0).mapNotNull { pkg ->
                        val info = pkg.applicationInfo ?: return@mapNotNull null
                        if (info.flags and ApplicationInfo.FLAG_SYSTEM != 0 ||
                            pkg.packageName == c001Application.packageName
                        ) return@mapNotNull null
                        AppItem(
                            label = info.loadLabel(pm).toString(),
                            packageInfo = pkg,
                            updateMd5 = Utils.getInstalledAppMd5(info),
                        )
                    }
                }
            } finally {
                isRefreshing = false
            }
        }
    }
}
