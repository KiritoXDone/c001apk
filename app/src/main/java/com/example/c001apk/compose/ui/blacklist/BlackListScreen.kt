package com.example.c001apk.compose.ui.blacklist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.logic.model.StringEntity
import com.example.c001apk.compose.ui.component.*
import com.example.c001apk.compose.util.makeToast
import com.google.gson.Gson
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text

private val BLACKLIST_GSON = Gson()
private val BLACKLIST_EXPORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss", Locale.ROOT)

/** Created by bggRGjQaUbCoE on 2024/6/16 */
enum class BlackListType { USER, TOPIC }

@Composable
fun BlackListScreen(
    onBackClick: () -> Unit,
    type: String,
    onViewUser: (String) -> Unit,
    onViewTopic: (String) -> Unit,
) {
    val listType = remember(type) { BlackListType.valueOf(type) }
    val viewModel = hiltViewModel<BlackListViewModel, BlackListViewModel.ViewModelFactory>(key = type) { factory ->
        factory.create(listType)
    }
    val entries by viewModel.blackList.collectAsStateWithLifecycle(initialValue = null)
    val blackList = entries.orEmpty()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val queryState = rememberSaveable(type, saver = TextFieldState.Saver) { TextFieldState() }
    var menu by remember(type) { mutableStateOf(false) }
    var showClearDialog by remember(type) { mutableStateOf(false) }

    val backupSAFLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) backup@{ uri ->
            if (uri == null) return@backup
            val snapshot = blackList.map { it.data }
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Cannot create export file")
                        output.use { it.write(BLACKLIST_GSON.toJson(snapshot).toByteArray()) }
                    }.isSuccess
                }
                context.makeToast(resources.getString(if (ok) R.string.blocklist_exported else R.string.export_failed))
            }
        }

    fun onBackup() {
        if (blackList.isEmpty()) {
            context.makeToast(resources.getString(R.string.blocklist_empty))
        } else {
            try {
                val date = LocalDateTime.now().format(BLACKLIST_EXPORT_DATE_FORMATTER)
                backupSAFLauncher.launch("${type.lowercase()}_blacklist_$date.json")
            } catch (e: Exception) {
                context.makeToast(resources.getString(R.string.export_failed))
                e.printStackTrace()
            }
        }
    }

    val restoreSAFLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) restore@{ uri ->
            if (uri == null) return@restore
            val existingSnapshot = blackList
            scope.launch {
                try {
                    val newEntities = withContext(Dispatchers.IO) {
                        val content =
                            context.contentResolver.openInputStream(uri)?.reader().use { it?.readText() }
                                ?: throw IOException("Backup file was damaged")
                        val dataList =
                            BLACKLIST_GSON.fromJson(content, Array<String>::class.java)?.asList()
                                ?: throw IOException("Backup file was damaged")
                        // 使用 HashSet 在后台线程 O(N + M) 去重，避免主线程 I/O 与二次方扫描。
                        val existing = existingSnapshot.mapTo(HashSet(existingSnapshot.size)) { it.data }
                        dataList.asSequence()
                            .filter { it !in existing }
                            .distinct()
                            .map { StringEntity(it) }
                            .toList()
                    }
                    if (newEntities.isNotEmpty()) viewModel.insertList(newEntities)
                    context.makeToast(resources.getString(R.string.blocklist_imported))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    context.makeToast(resources.getString(R.string.blocklist_import_failed))
                    e.printStackTrace()
                }
            }
        }

    fun onRestore() {
        try {
            restoreSAFLauncher.launch("application/json")
        } catch (e: Exception) {
            context.makeToast(resources.getString(R.string.blocklist_import_failed))
            e.printStackTrace()
        }
    }

    MiuixScaffold(
        topBar = {
            MiuixTopBar(
                title = stringResource(if (listType == BlackListType.USER) R.string.settings_user_blocklist else R.string.settings_topic_blocklist),
                navigationIcon = { BackButton(onBackClick) },
                actions = {
                    MiuixMoreMenu(expanded = menu, onExpandedChange = { menu = it }) {
                        MiuixMenuItem(text = { Text(stringResource(R.string.action_import)) }, onClick = { menu = false; onRestore() })
                        MiuixMenuItem(text = { Text(stringResource(R.string.action_export)) }, enabled = blackList.isNotEmpty(),
                            onClick = { menu = false; onBackup() })
                        MiuixMenuItem(text = { Text(stringResource(R.string.action_clear_all)) }, enabled = blackList.isNotEmpty(),
                            onClick = { menu = false; showClearDialog = true })
                    }
                },
            )
        },
    ) { padding ->
        BlackListContent(
            type = listType, entries = entries, queryState = queryState, padding = padding,
            onAdd = {
                val value = queryState.text.toString().trim()
                if (value.isNotEmpty()) {
                    viewModel.save(value)
                    queryState.clearText()
                }
            },
            onOpen = { if (listType == BlackListType.USER) onViewUser(it) else onViewTopic(it) },
            onRemove = viewModel::delete,
        )
    }
    if (showClearDialog) {
        MiuixAlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(if (listType == BlackListType.USER) R.string.blocklist_clear_users else R.string.blocklist_clear_topics),
                Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            confirmButton = {
                MiuixDialogButton(onClick = { showClearDialog = false; viewModel.clearAll() }, destructive = true) { Text(stringResource(R.string.action_clear)) }
            },
            dismissButton = { MiuixDialogButton(onClick = { showClearDialog = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    val toastText = viewModel.toastText
    LaunchedEffect(toastText) {
        toastText?.let {
            context.makeToast(it)
            viewModel.reset()
        }
    }
}
