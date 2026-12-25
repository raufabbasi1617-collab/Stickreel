package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext

enum class ExportQuality(
    val label: String,
    val shortSidePx: Int,
    val longSidePx: Int,
    val fps: Int,
    val bitRate: Int,
) {
    FAST_480P("Fast 480p", 480, 854, 12, 1_800_000),
    HD_720P("HD 720p", 720, 1280, 15, 3_600_000),
}

data class ExportProgress(
    val fraction: Float,
    val currentFrame: Int,
    val totalFrames: Int,
    val stage: String,
)

data class ExportResult(
    val galleryUri: Uri,
    val shareUri: Uri,
    val displayName: String,
    val sizeBytes: Long,
)

class StickmanVideoExporter(private val context: Context) {

    suspend fun exportToMp4(
        video: StickmanVideo,
        quality: ExportQuality,
        includeSubtitles: Boolean,
        onProgress: (ExportProgress) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        val rawWidth = if (video.aspect == VideoAspect.LANDSCAPE_16_9) quality.longSidePx else quality.shortSidePx
        val rawHeight = if (video.aspect == VideoAspect.LANDSCAPE_16_9) quality.shortSidePx else quality.longSidePx
        val width = (rawWidth / 16) * 16
        val height = (rawHeight / 16) * 16
        val fps = quality.fps
        val totalFrames = (video.durationSeconds * fps).toInt().coerceAtLeast(fps)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = video.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "stickreel" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        val outputFile = File(exportsDir, fileName)

        val renderer = StickmanRenderer()
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, quality.bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                codec.signalEndOfInputStream()
            }
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) error("Encoder output format changed twice")
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIndex >= 0 -> {
                        val encoded = codec.getOutputBuffer(outIndex)
                            ?: error("Encoder output buffer was null")
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size != 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        }

        try {
            for (frameIndex in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val timeSec = frameIndex.toFloat() / fps.toFloat()

                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        video = video,
                        timeSeconds = timeSec,
                        showSubtitles = includeSubtitles,
                        showWatermark = true,
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frameIndex % 6 == 0 || frameIndex == totalFrames - 1) {
                    val pct = (frameIndex + 1).toFloat() / totalFrames.toFloat()
                    onProgress(
                        ExportProgress(
                            fraction = pct * 0.94f,
                            currentFrame = frameIndex + 1,
                            totalFrames = totalFrames,
                            stage = "Rendering frame ${frameIndex + 1} / $totalFrames",
                        )
                    )
                }
            }

            onProgress(
                ExportProgress(
                    fraction = 0.96f,
                    currentFrame = totalFrames,
                    totalFrames = totalFrames,
                    stage = "Finalizing MP4 video...",
                )
            )
            drainEncoder(endOfStream = true)
        } catch (e: CancellationException) {
            outputFile.delete()
            throw e
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile,
        )
        val galleryUri = saveToGallery(outputFile, fileName) ?: shareUri

        onProgress(
            ExportProgress(
                fraction = 1f,
                currentFrame = totalFrames,
                totalFrames = totalFrames,
                stage = "Saved to Gallery!",
            )
        )

        ExportResult(
            galleryUri = galleryUri,
            shareUri = shareUri,
            displayName = fileName,
            sizeBytes = outputFile.length(),
        )
    }

    private fun saveToGallery(source: File, fileName: String): Uri? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/StickReel")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(source).use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}
