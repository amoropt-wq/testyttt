package com.example.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.OverlayConfig
import com.example.engine.OverlayControlMode
import com.example.ui.EditorUiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoseDanger
import kotlin.math.roundToInt

@Composable
fun OverlayToolPanel(
    state: EditorUiState,
    onToggleOverlay: (Boolean) -> Unit,
    onUpdateOverlayConfig: ((OverlayConfig) -> OverlayConfig) -> Unit,
    onTriggerPlayStop: () -> Unit,
    onTriggerRemoteKey: (String) -> Unit,
    onToggleMacro: () -> Unit,
    onSetMacroInterval: (Int) -> Unit,
    onTriggerQuickApi: (String, String) -> Unit,
    onUpdateNoteText: (String) -> Unit,
    onMediaPicked: (Uri, String) -> Unit
) {
    val overlay = state.project?.current?.overlayConfig ?: OverlayConfig()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onMediaPicked(it, "Foto") } }
    )
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onMediaPicked(it, "Video") } }
    )
    val allMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { onMediaPicked(it, "Media") } }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = if (overlay.enabled) EmeraldSuccess.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = null,
                        tint = if (overlay.enabled) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (overlay.enabled) "Overlay Aplikasi Target Aktif" else "Aktifkan Overlay Aplikasi Target",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Disematkan ke layar aplikasi yang dibuat & diekspor ke aset APK (bukan untuk editor pembuat).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = overlay.enabled,
                        onCheckedChange = onToggleOverlay,
                        modifier = Modifier.testTag("overlay_enable_switch")
                    )
                }
            }
        }

        // Mode Tombol Overlay: Play/Stop, Remote, Auto-Tap, Webhook API, Catatan, Media Upload
        item {
            Text(
                text = "Fungsi Tombol Overlay (Aplikasi Hasil)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayControlMode.entries.forEach { mode ->
                    FilterChip(
                        selected = overlay.controlMode == mode,
                        onClick = {
                            onUpdateOverlayConfig { it.copy(controlMode = mode, enabled = true) }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = when (mode) {
                                    OverlayControlMode.PLAY_STOP -> Icons.Filled.PlayArrow
                                    OverlayControlMode.REMOTE_DPAD -> Icons.Filled.SettingsRemote
                                    OverlayControlMode.AUTO_MACRO -> Icons.Filled.TouchApp
                                    OverlayControlMode.QUICK_API -> Icons.Filled.Http
                                    OverlayControlMode.FLOATING_NOTE -> Icons.Filled.EditNote
                                    OverlayControlMode.MEDIA_UPLOAD -> Icons.Filled.PermMedia
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("overlay_mode_${mode.name}")
                    )
                }
            }
        }

        // Interactive quick panel for Play/Stop or Remote control
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (overlay.controlMode == OverlayControlMode.PLAY_STOP) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kontrol Play / Stop", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = if (overlay.isPlaying) "STATUS: PLAY" else "STATUS: STOP",
                                style = MonoCodeStyle,
                                color = if (overlay.isPlaying) EmeraldSuccess else RoseDanger
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!overlay.isPlaying) onTriggerPlayStop()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overlay_play_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play")
                            }
                            Button(
                                onClick = {
                                    if (overlay.isPlaying) onTriggerPlayStop()
                                    else onUpdateOverlayConfig { it.copy(enabled = true, isPlaying = false) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overlay_stop_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop")
                            }
                        }
                    } else if (overlay.controlMode == OverlayControlMode.REMOTE_DPAD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Remote Kontrol Overlay", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "TOMBOL: ${overlay.activeRemoteKey}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onTriggerRemoteKey("ATAS") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("remote_up_btn")
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Atas")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onTriggerRemoteKey("KIRI") },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("remote_left_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Kiri")
                                }
                                Button(
                                    onClick = { onTriggerRemoteKey("OK") },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("remote_ok_btn")
                                ) {
                                    Icon(Icons.Filled.RadioButtonChecked, contentDescription = "OK", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("OK")
                                }
                                OutlinedButton(
                                    onClick = { onTriggerRemoteKey("KANAN") },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("remote_right_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Kanan")
                                }
                            }
                            OutlinedButton(
                                onClick = { onTriggerRemoteKey("BAWAH") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("remote_down_btn")
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Bawah")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onTriggerRemoteKey("VOL-") },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) { Text("VOL-") }
                                OutlinedButton(
                                    onClick = { onTriggerRemoteKey("BACK") },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) { Text("BACK") }
                                OutlinedButton(
                                    onClick = { onTriggerRemoteKey("VOL+") },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) { Text("VOL+") }
                            }
                        }
                    } else if (overlay.controlMode == OverlayControlMode.AUTO_MACRO) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Tap & Scroll Macro", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "SIKLUS: #${overlay.macroCycleCount}",
                                style = MonoCodeStyle,
                                color = if (overlay.macroRunning) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 5).forEach { sec ->
                                FilterChip(
                                    selected = overlay.macroIntervalSec == sec,
                                    onClick = { onSetMacroInterval(sec) },
                                    label = { Text("Interval ${sec}d") },
                                    modifier = Modifier.testTag("macro_interval_$sec")
                                )
                            }
                        }
                        Button(
                            onClick = onToggleMacro,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (overlay.macroRunning) RoseDanger else EmeraldSuccess
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("overlay_macro_toggle_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (overlay.macroRunning) Icons.Filled.Stop else Icons.Filled.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (overlay.macroRunning) "Hentikan Auto-Tap" else "Mulai Auto-Tap (${overlay.macroIntervalSec}d)")
                        }
                    } else if (overlay.controlMode == OverlayControlMode.QUICK_API) {
                        Text("Pintasan Webhook API Overlay", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(
                            value = overlay.quickApiUrl,
                            onValueChange = { url ->
                                onUpdateOverlayConfig { it.copy(quickApiUrl = url) }
                            },
                            label = { Text("URL Endpoint Webhook") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overlay_quick_api_url")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onTriggerQuickApi(overlay.quickApiUrl, "POST") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overlay_send_post_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Kirim POST")
                            }
                            OutlinedButton(
                                onClick = { onTriggerQuickApi(overlay.quickApiUrl, "GET") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("overlay_send_get_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Kirim GET")
                            }
                        }
                    } else if (overlay.controlMode == OverlayControlMode.FLOATING_NOTE) {
                        Text("Catatan / Script Mengambang", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(
                            value = overlay.noteText,
                            onValueChange = onUpdateNoteText,
                            label = { Text("Teks ditampilkan di Overlay") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overlay_note_input")
                        )
                    } else {
                        Text("Pintasan Overlay Upload Media", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Overlay melayang menampilkan tombol cepat unggah foto dan video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Pengaturan Ukuran & Transparansi Overlay
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Pengaturan Ukuran Overlay (Aplikasi Target)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Kecil", 175f, 112f),
                            Triple("Sedang", 224f, 136f),
                            Triple("Besar", 292f, 178f)
                        ).forEach { (title, w, h) ->
                            FilterChip(
                                selected = kotlin.math.abs(overlay.widthDp - w) < 8f,
                                onClick = {
                                    onUpdateOverlayConfig { it.copy(widthDp = w, heightDp = h, enabled = true) }
                                },
                                label = { Text("$title (${w.toInt()}dp)") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lebar Overlay", style = MaterialTheme.typography.labelMedium)
                        Text("${overlay.widthDp.roundToInt()} dp", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = overlay.widthDp,
                        onValueChange = { w -> onUpdateOverlayConfig { it.copy(widthDp = w) } },
                        valueRange = 160f..320f,
                        modifier = Modifier.testTag("overlay_width_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tinggi Overlay", style = MaterialTheme.typography.labelMedium)
                        Text("${overlay.heightDp.roundToInt()} dp", style = MonoCodeStyle, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = overlay.heightDp,
                        onValueChange = { h -> onUpdateOverlayConfig { it.copy(heightDp = h) } },
                        valueRange = 104f..220f,
                        modifier = Modifier.testTag("overlay_height_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Transparansi", style = MaterialTheme.typography.labelMedium)
                        Text("${(overlay.opacity * 100).roundToInt()}%", style = MonoCodeStyle)
                    }
                    Slider(
                        value = overlay.opacity,
                        onValueChange = { a -> onUpdateOverlayConfig { it.copy(opacity = a) } },
                        valueRange = 0.45f..1f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sudut Melengkung", style = MaterialTheme.typography.labelMedium)
                        Text("${overlay.cornerRadiusDp.roundToInt()} dp", style = MonoCodeStyle)
                    }
                    Slider(
                        value = overlay.cornerRadiusDp,
                        onValueChange = { r -> onUpdateOverlayConfig { it.copy(cornerRadiusDp = r) } },
                        valueRange = 8f..28f
                    )
                }
            }
        }

        // Upload Foto & Video Lengkap (Android Photo Picker - Zero Storage Permission)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Upload Foto & Video Lengkap",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Menggunakan Android Photo Picker resmi (tanpa izin penyimpanan luas) untuk memilih foto, video, atau keduanya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("upload_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Foto", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("upload_video_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Video", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = {
                            allMediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("upload_all_media_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih Foto & Video Lengkap")
                    }
                }
            }
        }

        if (state.uploadedMediaItems.isNotEmpty()) {
            item {
                Text(
                    text = "Daftar Media Terpilih (${state.uploadedMediaItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.uploadedMediaItems, key = { it.id }) { media ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (media.mediaType == "Video") Icons.Filled.VideoLibrary else Icons.Filled.AddPhotoAlternate,
                            contentDescription = media.mediaType,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${media.mediaType} • ${media.byteSizeLabel}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (state.overlayLogs.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Log Sinyal Overlay Aplikasi Target & Media",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        state.overlayLogs.take(5).forEach { log ->
                            Text("• $log", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
