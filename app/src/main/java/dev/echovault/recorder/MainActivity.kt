package dev.echovault.recorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : ComponentActivity() {
    private var player: MediaPlayer? = null
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }
    private val importCallRecording = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val dir = File(getExternalFilesDir(null), "Recordings").apply { mkdirs() }
                val mime = contentResolver.getType(uri).orEmpty()
                val ext = when {
                    mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                    mime.contains("wav") -> "wav"
                    mime.contains("3gpp") || mime.contains("amr") -> "3gp"
                    else -> "m4a"
                }
                val out = File(dir, "Call_" + System.currentTimeMillis() + "." + ext)
                contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { output -> input.copyTo(output) } }
            }
            refresh()
        }
    }

    private fun refresh() { setContent { EchoVaultScreen() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refresh()
    }

    private fun startRecording() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (android.os.Build.VERSION.SDK_INT >= 33) needed.add(Manifest.permission.POST_NOTIFICATIONS)
        if (needed.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
            permissions.launch(needed.toTypedArray()); return
        }
        ContextCompat.startForegroundService(this, Intent(this, RecordingService::class.java).setAction(RecordingService.ACTION_START))
    }

    @Composable private fun EchoVaultScreen() {
        var recording by remember { mutableStateOf(RecordingService.isRecording) }
        var files by remember { mutableStateOf(recordings()) }
        val ink = Color(0xFF40345E)
        MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF7962B5), background = Color(0xFFFAF8FF), surface = Color.White)) {
            Surface(Modifier.fillMaxSize(), color = Color(0xFFFAF8FF)) {
                Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("EchoVault", style = MaterialTheme.typography.headlineLarge, color = ink)
                    Text("Your voice, safely saved", color = Color.Gray)
                    Spacer(Modifier.height(24.dp))
                    Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFFEDE7FA), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Mic, null, tint = ink, modifier = Modifier.size(52.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(if (recording) "Recording in progress" else "Ready to record", style = MaterialTheme.typography.titleLarge, color = ink)
                            Spacer(Modifier.height(18.dp))
                            Button(onClick = {
                                if (recording) stopService(Intent(this@MainActivity, RecordingService::class.java).setAction(RecordingService.ACTION_STOP))
                                else startRecording()
                                recording = !recording
                                files = recordings()
                            }) {
                                Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (recording) "Stop recording" else "Start recording")
                            }
                            Text("Android displays a notification while recording.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = ink)
                                Spacer(Modifier.width(8.dp))
                                Text("Phone call recordings", style = MaterialTheme.typography.titleMedium, color = ink)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Android does not let ordinary apps directly capture both sides of cellular calls. If your Samsung Phone app offers call recording, enable it in Phone > ⋮ > Settings > Record calls. Availability depends on your region and software.",
                                style = MaterialTheme.typography.bodySmall, color = Color.DarkGray
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    if (!recording) {
                                        startRecording()
                                        recording = true
                                    }
                                },
                                enabled = !recording,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Record a call on speaker")
                            }
                            Text(
                                "During a call, turn on Speaker first, tell the other person that recording is starting, then tap the button. This records nearby sound through the microphone; Android may silence or limit call audio, so the other person's voice is not guaranteed.",
                                style = MaterialTheme.typography.bodySmall, color = Color.DarkGray
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { importCallRecording.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Call, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Import a call recording")
                            }
                            Text("Imported files are copied into your EchoVault recordings list.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Your recordings", style = MaterialTheme.typography.titleLarge, color = ink)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { files = recordings() }) { Text("Refresh") }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(files, key = { it.absolutePath }) { file ->
                            Card(shape = RoundedCornerShape(18.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name)
                                        Text("%.1f MB".format(file.length() / 1048576f), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                    IconButton(onClick = { runCatching { player?.release(); player = MediaPlayer().apply { setDataSource(file.absolutePath); prepare(); start() } } }) { Icon(Icons.Default.PlayArrow, "Play") }
                                    IconButton(onClick = { file.delete(); files = recordings() }) { Icon(Icons.Default.Delete, "Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun recordings(): List<File> =
        getExternalFilesDir(null)?.resolve("Recordings")?.listFiles()
            ?.filter { it.extension in setOf("m4a", "mp3", "wav", "3gp") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    override fun onDestroy() { player?.release(); super.onDestroy() }
}
