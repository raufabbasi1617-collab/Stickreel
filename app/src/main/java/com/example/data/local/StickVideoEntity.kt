package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.StickSceneJsonCodec
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.VideoAspect

@Entity(tableName = "stick_videos")
data class StickVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val prompt: String,
    val styleName: String,
    val aspectName: String,
    val durationSeconds: Float,
    val sceneCount: Int,
    val scenesJson: String,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false,
    val exportedUri: String? = null,
) {
    fun toDomain(): StickmanVideo = StickmanVideo(
        id = id,
        title = title,
        prompt = prompt,
        style = StickmanStyle.fromName(styleName),
        aspect = VideoAspect.fromName(aspectName),
        durationSeconds = durationSeconds,
        scenes = StickSceneJsonCodec.decodeScenes(scenesJson),
        createdAtMillis = createdAtMillis,
        isFavorite = isFavorite,
        exportedUri = exportedUri,
    )

    companion object {
        fun fromDomain(video: StickmanVideo): StickVideoEntity = StickVideoEntity(
            id = video.id,
            title = video.title,
            prompt = video.prompt,
            styleName = video.style.name,
            aspectName = video.aspect.name,
            durationSeconds = video.durationSeconds,
            sceneCount = video.scenes.size,
            scenesJson = StickSceneJsonCodec.encodeScenes(video.scenes),
            createdAtMillis = video.createdAtMillis,
            isFavorite = video.isFavorite,
            exportedUri = video.exportedUri,
        )
    }
}
