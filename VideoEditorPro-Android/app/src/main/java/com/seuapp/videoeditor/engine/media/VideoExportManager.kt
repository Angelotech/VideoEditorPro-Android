package com.seuapp.videoeditor.engine.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.seuapp.videoeditor.data.model.AspectRatio
import com.seuapp.videoeditor.data.model.ClipItem
import com.seuapp.videoeditor.data.model.ExportResolution
import java.io.File

@UnstableApi
class VideoExportManager(private val context: Context) {

    fun exportProject(
        clips: List<ClipItem>,
        aspectRatio: AspectRatio,
        resolution: ExportResolution,
        audioOnlyMp3: Boolean = false,
        onComplete: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        if (clips.isEmpty()) {
            onError("Nenhum clipe na timeline para exportar.")
            return
        }

        val extension = if (audioOnlyMp3) "m4a" else "mp4"
        val outputFile = File(context.getExternalFilesDir(null), "export_${System.currentTimeMillis()}.$extension")

        val editedItems = clips.filter { it.uri.isNotBlank() }.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.uri))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimStartMs + clip.durationMs)
                        .build()
                )
                .build()

            val videoEffects = buildList {
                add(Presentation.createForHeight(resolution.shortSide))
                if (clip.colorGrading.contrast != 1f) {
                    add(Contrast(clip.colorGrading.contrast - 1f))
                }
                if (clip.colorGrading.saturation != 1f) {
                    add(
                        HslAdjustment.Builder()
                            .adjustSaturation((clip.colorGrading.saturation - 1f) * 100f)
                            .build()
                    )
                }
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveVideo(audioOnlyMp3)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        }

        if (editedItems.isEmpty()) {
            onError("Adicione arquivos de vídeo ou áudio válidos antes de exportar.")
            return
        }

        val sequence = EditedMediaItemSequence(editedItems)
        val composition = Composition.Builder(listOf(sequence)).build()

        val transformerBuilder = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    onComplete(outputFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    onError(exportException.localizedMessage ?: "Erro desconhecido na exportação")
                }
            })

        if (audioOnlyMp3) {
            transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)
        } else {
            transformerBuilder.setVideoMimeType(MimeTypes.VIDEO_H264)
        }

        transformerBuilder.build().start(composition, outputFile.absolutePath)
    }
}
