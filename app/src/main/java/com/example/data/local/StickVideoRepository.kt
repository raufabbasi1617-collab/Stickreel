package com.example.data.local

import com.example.data.ai.GenerationProgress
import com.example.data.ai.StickmanAiDirector
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

class StickVideoRepository(
    private val dao: StickVideoDao,
    val quotaManager: DailyQuotaManager,
    private val aiDirector: StickmanAiDirector = StickmanAiDirector(),
) {
    val quotaState: StateFlow<DailyQuotaState> = quotaManager.state

    val allVideos: Flow<List<StickmanVideo>> = dao.observeAll().map { list ->
        list.mapNotNull { entity ->
            runCatching { entity.toDomain() }.getOrNull()
        }
    }

    val favoriteVideos: Flow<List<StickmanVideo>> = dao.observeFavorites().map { list ->
        list.mapNotNull { entity ->
            runCatching { entity.toDomain() }.getOrNull()
        }
    }

    suspend fun generateAndSave(
        prompt: String,
        style: StickmanStyle,
        aspect: VideoAspect,
        onProgress: (GenerationProgress) -> Unit,
    ): StickmanVideo {
        if (!quotaManager.canGenerate()) {
            val remaining = quotaManager.refresh().resetCountdown
            error("Daily free limit reached (10/10). New videos unlock in $remaining.")
        }

        val generated = aiDirector.generateStickmanVideo(
            userPrompt = prompt,
            style = style,
            aspect = aspect,
            onProgress = onProgress,
        )

        val newId = dao.insert(StickVideoEntity.fromDomain(generated))
        quotaManager.recordSuccessfulGeneration()
        return generated.copy(id = newId)
    }

    suspend fun updateVideo(video: StickmanVideo) {
        dao.update(StickVideoEntity.fromDomain(video))
    }

    suspend fun toggleFavorite(video: StickmanVideo) {
        dao.setFavorite(video.id, !video.isFavorite)
    }

    suspend fun saveExportedUri(videoId: Long, uri: String) {
        dao.setExportedUri(videoId, uri)
    }

    suspend fun deleteVideo(videoId: Long) {
        dao.deleteById(videoId)
    }
}
