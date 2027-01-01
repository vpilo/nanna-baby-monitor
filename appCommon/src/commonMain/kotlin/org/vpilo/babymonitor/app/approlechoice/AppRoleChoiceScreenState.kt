package org.vpilo.babymonitor.app.approlechoice

import org.vpilo.babymonitor.model.AppRole

data class AppRoleChoiceScreenState(
    val hasNoCamera: Boolean = true,
    val disabledRole: AppRole? = null,
)
