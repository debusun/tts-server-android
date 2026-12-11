package com.github.jing332.tts_server_android.compose.systts.plugin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jing332.common.utils.longToast
import com.github.jing332.compose.widgets.AppDialog
import com.github.jing332.database.dbm
import com.github.jing332.tts.speech.plugin.engine.util.MultiTtsVoicePackImporter
import com.github.jing332.tts_server_android.R
import com.github.jing332.tts_server_android.ui.AppActivityResultContracts
import com.github.jing332.tts_server_android.ui.FilePickerActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 导入旧版 MultiTTS 语音包（ZIP 格式，含 config.yaml）。
 *
 * 内置语音包在应用首次启动时已自动导入，这里用于导入外部的语音包文件。
 */
@Composable
fun VoicePackImportDialog(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf<String?>(null) }

    fun importBytes(bytes: ByteArray, groupName: String) {
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    MultiTtsVoicePackImporter.convert(
                        zipBytes = bytes,
                        pluginId = BuiltinPluginInstaller.EDGE_PLUGIN_ID,
                        groupName = groupName,
                    )
                }
            }
            parsed.onSuccess { r ->
                if (r == null) {
                    statusText = context.getString(R.string.voice_pack_invalid)
                } else {
                    dbm.systemTtsV2.insertGroup(r.group)
                    r.ttsList.forEach { dbm.systemTtsV2.insert(it) }
                    context.longToast(
                        context.getString(R.string.voice_pack_import_success, r.ttsList.size)
                    )
                    onDismissRequest()
                }
            }.onFailure {
                statusText = it.message ?: context.getString(R.string.voice_pack_invalid)
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = AppActivityResultContracts.filePickerActivity()
    ) { result ->
        val uri = result.second ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选文件")
                }
            }
            bytes.onSuccess { importBytes(it, "MultiTTS 语音包") }
                .onFailure { statusText = it.message ?: context.getString(R.string.voice_pack_invalid) }
        }
    }

    AppDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(id = R.string.import_voice_pack)) },
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(id = R.string.voice_pack_import_desc))
                if (statusText != null) {
                    Text(
                        text = statusText!!,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        buttons = {
            TextButton(onClick = {
                launcher.launch(
                    FilePickerActivity.RequestSelectFile(
                        listOf("application/zip", "application/octet-stream", "*/*")
                    )
                )
            }) { Text(stringResource(id = R.string.select_file)) }

            TextButton(onClick = onDismissRequest) { Text(stringResource(id = R.string.close)) }
        }
    )
}
