package com.seuapp.videoeditor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.seuapp.videoeditor.data.model.*
import com.seuapp.videoeditor.engine.media.VideoExportManager
import com.seuapp.videoeditor.ui.editor.CapCutStyleTimeline
import com.seuapp.videoeditor.ui.theme.*
import java.util.UUID

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VideoEditorTheme {
                EditorMainScreen()
            }
        }
    }
}

@UnstableApi
@Composable
fun EditorMainScreen() {
    val context = LocalContext.current
    val exportManager = remember { VideoExportManager(context) }

    var selectedRatio by remember { mutableStateOf(AspectRatio.RATIO_9_16) }
    var currentTimeMs by remember { mutableLongStateOf(0L) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf("Pronto para editar") }

    var showExportDialog by remember { mutableStateOf(false) }
    var showTransitionsDialog by remember { mutableStateOf(false) }
    var showFontsDialog by remember { mutableStateOf(false) }

    val clips = remember {
        mutableStateListOf(
            ClipItem("1", "Vídeo Intro", "", LayerType.MAIN_VIDEO, 0L, 5000L),
            ClipItem("2", "Cena 2", "", LayerType.MAIN_VIDEO, 5000L, 4000L),
            ClipItem("3", "Textura Film", "", LayerType.OVERLAY, 1000L, 3000L),
            ClipItem("4", "Trilha MP3", "", LayerType.AUDIO, 0L, 9000L)
        )
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val isAudio = context.contentResolver.getType(it)?.startsWith("audio") == true
            val newId = UUID.randomUUID().toString()
            clips.add(
                ClipItem(
                    id = newId,
                    title = if (isAudio) "Áudio Importado" else "Clipe Importado",
                    uri = it.toString(),
                    layerType = if (isAudio) LayerType.AUDIO else LayerType.MAIN_VIDEO,
                    startTimeMs = currentTimeMs,
                    durationMs = 5000L
                )
            )
            selectedClipId = newId
            statusMessage = "Mídia adicionada à timeline"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AspectRatio.entries.take(4).forEach { ratio ->
                    val active = ratio == selectedRatio
                    FilterChip(
                        selected = active,
                        onClick = { selectedRatio = ratio },
                        label = { Text(ratio.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VibrantOrange,
                            selectedLabelColor = PureWhite,
                            containerColor = DarkSurface,
                            labelColor = MutedGray
                        )
                    )
                }
            }

            Button(
                onClick = { showExportDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = VibrantOrange),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Exportar", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(selectedRatio.ratio)
                    .fillMaxHeight()
                    .background(Color.Black, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Preview (${selectedRatio.label}) • ${"%.1f".format(currentTimeMs / 1000.0)}s",
                        color = PureWhite,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = statusMessage, color = VibrantOrange, fontSize = 11.sp)
                }
            }
        }

        CapCutStyleTimeline(
            clips = clips,
            selectedClipId = selectedClipId,
            onSelectClip = { selectedClipId = it },
            onPositionChangeMs = { currentTimeMs = it }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            TextButton(onClick = { mediaPicker.launch("*/*") }) {
                Text("+ Mídia", color = VibrantOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = {
                val index = clips.indexOfFirst { it.id == selectedClipId }
                if (index != -1 && clips[index].durationMs > 1000L) {
                    val target = clips[index]
                    val half = target.durationMs / 2
                    clips[index] = target.copy(durationMs = half)
                    clips.add(
                        index + 1,
                        target.copy(
                            id = UUID.randomUUID().toString(),
                            title = "${target.title} (2)",
                            startTimeMs = target.startTimeMs + half,
                            durationMs = half
                        )
                    )
                    statusMessage = "Clipe dividido"
                }
            }) {
                Text("Dividir", color = PureWhite, fontSize = 11.sp)
            }
            TextButton(onClick = { showFontsDialog = true }) {
                Text("Texto", color = PureWhite, fontSize = 11.sp)
            }
            TextButton(onClick = { showTransitionsDialog = true }) {
                Text("Transição", color = PureWhite, fontSize = 11.sp)
            }
            TextButton(onClick = {
                val selected = clips.find { it.id == selectedClipId }
                if (selected != null && selected.layerType == LayerType.MAIN_VIDEO) {
                    clips.add(
                        ClipItem(
                            id = UUID.randomUUID().toString(),
                            title = "Áudio Extraído",
                            uri = selected.uri,
                            layerType = LayerType.AUDIO,
                            startTimeMs = selected.startTimeMs,
                            durationMs = selected.durationMs
                        )
                    )
                    statusMessage = "Áudio extraído para trilha"
                }
            }) {
                Text("Extrair Áudio", color = PureWhite, fontSize = 11.sp)
            }
        }
    }

    if (showTransitionsDialog) {
        AlertDialog(
            onDismissRequest = { showTransitionsDialog = false },
            containerColor = DarkSurface,
            title = { Text("15 Transições Estilo Premiere", color = PureWhite) },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(TransitionType.entries) { transition ->
                        Text(
                            text = transition.displayName,
                            color = PureWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val idx = clips.indexOfFirst { it.id == selectedClipId }
                                    if (idx != -1) {
                                        clips[idx] = clips[idx].copy(
                                            entryTransition = TransitionConfig(transition),
                                            exitTransition = TransitionConfig(transition)
                                        )
                                        statusMessage = "Transição aplicada: ${transition.displayName}"
                                    }
                                    showTransitionsDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTransitionsDialog = false }) {
                    Text("Fechar", color = VibrantOrange)
                }
            }
        )
    }

    if (showFontsDialog) {
        AlertDialog(
            onDismissRequest = { showFontsDialog = false },
            containerColor = DarkSurface,
            title = { Text("15 Fontes Google Fonts", color = PureWhite) },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(DefaultGoogleFonts.top15Fonts) { font ->
                        Text(
                            text = font,
                            color = PureWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    clips.add(
                                        ClipItem(
                                            id = UUID.randomUUID().toString(),
                                            title = "Texto ($font)",
                                            uri = "",
                                            layerType = LayerType.TEXT,
                                            startTimeMs = currentTimeMs,
                                            durationMs = 3000L,
                                            textContent = "Novo Texto",
                                            fontFamilyName = font
                                        )
                                    )
                                    statusMessage = "Texto adicionado com fonte $font"
                                    showFontsDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontsDialog = false }) {
                    Text("+ Google Fonts", color = VibrantOrange)
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = DarkSurface,
            title = { Text("Exportar Projeto", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        Button(
                            onClick = {
                                showExportDialog = false
                                statusMessage = "Exportando em ${res.label}..."
                                exportManager.exportProject(
                                    clips = clips,
                                    aspectRatio = selectedRatio,
                                    resolution = res,
                                    onComplete = { file -> statusMessage = "Salvo: ${file.name}" },
                                    onError = { err -> statusMessage = err }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VibrantOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Vídeo ${res.label} (${selectedRatio.label})", color = PureWhite)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            statusMessage = "Extraindo áudio..."
                            exportManager.exportProject(
                                clips = clips,
                                aspectRatio = selectedRatio,
                                resolution = ExportResolution.HD_720P,
                                audioOnlyMp3 = true,
                                onComplete = { file -> statusMessage = "Áudio salvo: ${file.name}" },
                                onError = { err -> statusMessage = err }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Exportar Somente Áudio", color = PureWhite)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancelar", color = MutedGray)
                }
            }
        )
    }
}
