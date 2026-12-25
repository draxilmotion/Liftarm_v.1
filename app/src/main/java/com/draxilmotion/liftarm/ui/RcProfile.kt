package com.draxilmotion.liftarm.ui

data class RcTag(val text: String, val color: Long)

data class RcProfile(
    val id: Long,
    val name: String,
    val comment: String = "",
    val previewImage: String? = null,
    val tags: List<RcTag> = emptyList(),
    val isPinned: Boolean = false,
    val savedHubMac: String? = null,
    val savedHubName: String? = null
)

data class FullProfileExport(
    val version: Int = 2,
    val name: String,
    val comment: String,
    val tags: List<RcTag> = emptyList(),
    val layoutJson: String? = null,
    val railsJson: String? = null,
    val offsetsJson: String? = null,
    val gamepadConfigsJson: String? = null,
    val imageBase64: String? = null,
    val theme: String? = null,
    val dots: Boolean? = null,
    val backgroundBase64: String? = null
)
