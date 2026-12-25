package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GenerationProgress
import com.example.data.local.DailyQuotaManager
import com.example.data.local.DailyQuotaState
import com.example.data.local.StickDatabase
import com.example.data.local.StickVideoRepository
import com.example.data.model.PromptTemplate
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect
import com.example.engine.ExportProgress
import com.example.engine.ExportQuality
import com.example.engine.ExportResult
import com.example.engine.StickmanVideoExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "StickReelViewModel"

enum class AppTab(val label: String) {
    STUDIO("Studio"),
    LIBRARY("My Reels"),
    TEMPLATES("Ideas"),
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(val progress: GenerationProgress) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: ExportProgress) : ExportUiState
    data class Success(val result: ExportResult) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class StickReelViewModel(application: Application) : AndroidViewModel(application) {
    private val db = StickDatabase.getInstance(application)
    private val quotaManager = DailyQuotaManager(application)
    private val repository = StickVideoRepository(db.stickVideoDao(), quotaManager)
    private val exporter = StickmanVideoExporter(application)

    private val _selectedTab = MutableStateFlow(AppTab.STUDIO)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _selectedStyle = MutableStateFlow(StickmanStyle.PAPER_INK)
    val selectedStyle: StateFlow<StickmanStyle> = _selectedStyle.asStateFlow()

    private val _selectedAspect = MutableStateFlow(VideoAspect.LANDSCAPE_16_9)
    val selectedAspect: StateFlow<VideoAspect> = _selectedAspect.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _activeVideo = MutableStateFlow<StickmanVideo?>(null)
    val activeVideo: StateFlow<StickmanVideo?> = _activeVideo.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val quotaState: StateFlow<DailyQuotaState> = repository.quotaState

    val allVideos: StateFlow<List<StickmanVideo>> = repository.allVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteVideos: StateFlow<List<StickmanVideo>> = repository.favoriteVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var generationJob: Job? = null
    private var exportJob: Job? = null

    init {
        // Keep daily quota countdown live and auto-reset at midnight.
        viewModelScope.launch {
            while (isActive) {
                quotaManager.refresh()
                delay(1_000L)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun updatePrompt(value: String) {
        _promptText.value = value.take(600)
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun selectStyle(style: StickmanStyle) {
        _selectedStyle.value = style
    }

    fun selectAspect(aspect: VideoAspect) {
        _selectedAspect.value = aspect
    }

    fun applyTemplate(template: PromptTemplate) {
        _promptText.value = template.prompt
        _selectedStyle.value = template.recommendedStyle
        _selectedAspect.value = template.recommendedAspect
        _selectedTab.value = AppTab.STUDIO
        _snackbarMessage.value = "Loaded \"${template.title}\" template"
    }

    fun generateVideo() {
        val prompt = _promptText.value.trim()
        if (prompt.length < 6) {
            _generationState.value = GenerationUiState.Error("Write a short story or idea (at least 6 characters).")
            return
        }
        if (!quotaManager.canGenerate()) {
            val reset = quotaManager.refresh().resetCountdown
            _generationState.value = GenerationUiState.Error(
                "You used all 10 free videos for today. Resets in $reset."
            )
            return
        }
        if (generationJob?.isActive == true) return

        val style = _selectedStyle.value
        val aspect = _selectedAspect.value

        generationJob = viewModelScope.launch {
            _generationState.value = GenerationUiState.Generating(
                GenerationProgress(
                    stageLabel = "Starting AI Stickman Director...",
                    estimatedScenes = 0,
                    charsReceived = 0,
                    fraction = 0.05f,
                )
            )
            try {
                val created = repository.generateAndSave(
                    prompt = prompt,
                    style = style,
                    aspect = aspect,
                    onProgress = { prog ->
                        _generationState.value = GenerationUiState.Generating(prog)
                    },
                )
                _generationState.value = GenerationUiState.Idle
                _exportState.value = ExportUiState.Idle
                _activeVideo.value = created
                _snackbarMessage.value = "Your 2:00 Stickman video is ready!"
            } catch (e: CancellationException) {
                _generationState.value = GenerationUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Stickman video generation failed", e)
                val friendly = e.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "Could not generate video. Check connection and try again."
                _generationState.value = GenerationUiState.Error(friendly)
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _generationState.value = GenerationUiState.Idle
    }

    fun dismissGenerationError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun openVideo(video: StickmanVideo) {
        _exportState.value = ExportUiState.Idle
        _activeVideo.value = video
    }

    fun closePlayer() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
        _activeVideo.value = null
    }

    fun toggleFavorite(video: StickmanVideo) {
        viewModelScope.launch {
            repository.toggleFavorite(video)
            val current = _activeVideo.value
            if (current != null && current.id == video.id) {
                _activeVideo.value = current.copy(isFavorite = !current.isFavorite)
            }
        }
    }

    fun deleteVideo(video: StickmanVideo) {
        viewModelScope.launch {
            repository.deleteVideo(video.id)
            if (_activeVideo.value?.id == video.id) {
                _activeVideo.value = null
            }
            _snackbarMessage.value = "Deleted \"${video.title}\""
        }
    }

    fun updateActiveVideoStyle(style: StickmanStyle) {
        val current = _activeVideo.value ?: return
        if (current.style == style) return
        val updated = current.copy(style = style)
        _activeVideo.value = updated
        viewModelScope.launch {
            repository.updateVideo(updated)
        }
    }

    fun updateSceneNarration(sceneIndex: Int, newNarration: String) {
        val current = _activeVideo.value ?: return
        if (sceneIndex !in current.scenes.indices) return
        val updatedScenes = current.scenes.toMutableList()
        updatedScenes[sceneIndex] = updatedScenes[sceneIndex].copy(
            narration = newNarration.trim().take(220)
        )
        val updated = current.copy(scenes = updatedScenes)
        _activeVideo.value = updated
        viewModelScope.launch {
            repository.updateVideo(updated)
            _snackbarMessage.value = "Scene ${sceneIndex + 1} narration updated"
        }
    }

    fun exportActiveVideo(quality: ExportQuality, includeSubtitles: Boolean) {
        val video = _activeVideo.value ?: return
        if (exportJob?.isActive == true) return
        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(
                ExportProgress(0f, 0, (video.durationSeconds * quality.fps).toInt(), "Preparing encoder...")
            )
            try {
                val result = exporter.exportToMp4(
                    video = video,
                    quality = quality,
                    includeSubtitles = includeSubtitles,
                    onProgress = { prog ->
                        _exportState.value = ExportUiState.Exporting(prog)
                    },
                )
                repository.saveExportedUri(video.id, result.galleryUri.toString())
                _activeVideo.value = _activeVideo.value?.copy(exportedUri = result.galleryUri.toString())
                _exportState.value = ExportUiState.Success(result)
            } catch (e: CancellationException) {
                _exportState.value = ExportUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 export failed", e)
                _exportState.value = ExportUiState.Error(
                    e.localizedMessage ?: "Export failed on this device."
                )
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }
}
