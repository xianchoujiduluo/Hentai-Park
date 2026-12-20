package com.hentaipark.hentai_park

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import uniffi.park_ffi.PluginChange
import uniffi.park_ffi.PluginOffer

// 添加站点流程：地址输入 → 源仓库列表 → 安装确认。页面和弹窗共用同一套状态，
// 避免为了加一个站点跳转到其它页面。
@Composable
internal fun SiteInstallFlow(
    prefs: ReaderPreferences,
    visible: Boolean,
    onDismiss: () -> Unit,
    onInstalled: (List<PluginChange>, String?) -> Unit,
) {
    if (!visible) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    var address by rememberSaveable { mutableStateOf("") }
    var repository by remember { mutableStateOf<List<JSONObject>?>(null) }
    var offer by remember { mutableStateOf<PluginOffer?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    DisposableEffect(offer) { val saved = offer; onDispose { saved?.close() } }
    fun work(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "站点加载失败，请重试" }
            finally { busy = false }
        }
    }
    fun close() {
        if (busy) return
        onDismiss()
    }
    if (offer == null && repository == null) {
        var pasteFailed by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = ::close, title = { Text(prefs.tr("添加站点")) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = address, onValueChange = { address = it; pasteFailed = false; message = null },
                    enabled = !busy, singleLine = true, placeholder = { Text("https://") },
                    supportingText = { Text(prefs.tr("输入站点脚本（.js）或站点仓库（index.json）的地址。")) },
                    trailingIcon = {
                        TextButton(enabled = !busy, onClick = {
                            try {
                                val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                val clip = clipboard?.primaryClip
                                if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text?.let { address = it.toString().trim() }
                                pasteFailed = false
                            } catch (_: SecurityException) { pasteFailed = true }
                        }) { Text(prefs.tr("粘贴")) }
                    })
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (pasteFailed) Text(prefs.tr("无法读取剪贴板，请重试"), color = MaterialTheme.colorScheme.error)
                message?.let { Text(prefs.tr(it), color = MaterialTheme.colorScheme.error) }
            }
        }, dismissButton = { TextButton(enabled = !busy, onClick = ::close) { Text(prefs.tr("取消")) } }, confirmButton = {
            TextButton(enabled = address.isNotBlank() && !busy, onClick = {
                val target = address.trim()
                work {
                    if (android.net.Uri.parse(target).lastPathSegment?.endsWith(".json", true) == true) {
                        repository = JSONArray(sourceCall(context, prefs.proxy) { s, r -> s.pluginRepository(target, r) }).objects()
                    } else offer = sourceCall(context, prefs.proxy) { s, r -> s.previewPluginUrl(target, null, version, r) }
                }
            }) { Text(prefs.tr("预览")) }
        })
    }
    if (offer == null) repository?.let { entries ->
        val linked = entries.filterNot { it.isNull("linkVersion") }.mapNotNull { it.optText("key") }
        AlertDialog(onDismissRequest = ::close, title = { Text(prefs.tr("添加站点")) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let { Text(prefs.tr(it), color = MaterialTheme.colorScheme.error) }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    if (linked.isNotEmpty()) item {
                        Text(linked.joinToString(" · "))
                        Button(enabled = !busy, onClick = {
                            work {
                                sourceCall(context, prefs.proxy) { service, request ->
                                    service.linkPluginRepository(entries.first().getString("repositoryUrl"), linked, request)
                                }
                                val (changes, notice) = try { checkInstalledPlugins(context, prefs) }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { emptyList<PluginChange>() to "部分站点更新失败" }
                                onInstalled(changes, notice)
                            }
                        }) { Text(prefs.tr("关联已安装站点并检查更新")) }
                    }
                    if (entries.isEmpty()) item {
                        Text(prefs.tr("暂无内容"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(entries) { entry ->
                        Box(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = !busy) {
                                    work {
                                        val next = sourceCall(context, prefs.proxy) { s, r ->
                                            s.previewRepositoryPlugin(entry.getString("url"),
                                                entry.optText("sha256"), entry.getString("repositoryUrl"),
                                                entry.optText("key"), version, r)
                                        }
                                        offer = next
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                        ) {
                            RepositoryEntrySummary(prefs, entry)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(enabled = !busy, onClick = ::close) { Text(prefs.tr("取消")) } })
    }
    offer?.let { candidate ->
        PluginReview(prefs, candidate, busy, message, cancel = { offer = null; message = null }) {
            work {
                sourceCall(context, prefs.proxy) { s, r -> s.applyPluginChange(context, candidate, r) }
                prefs.displayOrder.clear()
                offer = null
                onInstalled(emptyList(), null)
            }
        }
    }
}

@Composable
internal fun RepositoryEntrySummary(prefs: ReaderPreferences, entry: JSONObject) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(entry.optText("name") ?: entry.optText("key").orEmpty(),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary)
        val detail = listOfNotNull(
            entry.optText("category")?.let { prefs.tr(domainNames[it] ?: it) },
            entry.optText("version")?.let { "v$it" },
            entry.optText("type")?.let { type -> prefs.tr(typeName(type)) }
        ).joinToString(" · ")
        if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        entry.optText("description")?.let { summary ->
            Text(summary, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal fun JSONObject.optText(field: String): String? =
    if (isNull(field)) null else optString(field).trim().takeIf(String::isNotEmpty)

// 内容类型的中文名。与发现页分类名保持同一套叫法。
internal fun typeName(type: String): String = when (type) {
    "video" -> "视频"
    "comic" -> "漫画"
    "novel" -> "小说"
    "voice" -> "音频"
    "game" -> "游戏"
    "tavern" -> "酒馆"
    "article" -> "文章"
    else -> type
}
