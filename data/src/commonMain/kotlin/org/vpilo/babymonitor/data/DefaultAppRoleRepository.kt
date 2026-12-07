package org.vpilo.babymonitor.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.vpilo.babymonitor.data.settings.AppRole
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.model.repository.AppRoleRepository
import org.vpilo.babymonitor.settings.model.Setting
import org.vpilo.babymonitor.settings.model.repository.SettingsRepository

internal class DefaultAppRoleRepository(
    private val settingsRepository: SettingsRepository,
) : AppRoleRepository {
    override val appRole: Flow<AppRole> = settingsRepository.flowOf(Setting.AppRole)

    private val mutableLastRole = MutableStateFlow(AppRole.UNDECIDED)
    override val lastRole: StateFlow<AppRole> = mutableLastRole.asStateFlow()

    override suspend fun chooseRole(appRole: AppRole) {
        val previousRole = this.appRole.first()
        if (previousRole != AppRole.UNDECIDED && previousRole != appRole) {
            mutableLastRole.value = previousRole
        }
        settingsRepository.save(Setting.AppRole, appRole)
    }
}
