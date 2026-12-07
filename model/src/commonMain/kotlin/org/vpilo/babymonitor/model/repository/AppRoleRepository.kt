package org.vpilo.babymonitor.model.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.vpilo.babymonitor.model.AppRole

interface AppRoleRepository {
    val appRole: Flow<AppRole>

    /** When changing between roles, the last one to be selected will be remembered by this value. Not persisted. */
    val lastRole: StateFlow<AppRole>

    suspend fun chooseRole(appRole: AppRole)
}
