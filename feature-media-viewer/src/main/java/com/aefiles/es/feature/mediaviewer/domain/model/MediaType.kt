package com.aefiles.es.feature.mediaviewer.domain.model

enum class MediaType(val label: String) {
    IMAGE("Image"),
    VIDEO("Video"),
    AUDIO("Audio"),
    DOCUMENT("Document"),
    ARCHIVE("Archive"),
    OTHER("File");

    val isMedia: Boolean
        get() = this == IMAGE || this == VIDEO || this == AUDIO
}
