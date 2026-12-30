package org.vpilo.babymonitor.settings.presentation.composables

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.vpilo.babymonitor.model.viewmodel.AppViewModel

data class MenuItemState<T>(
    val isAvailable: Boolean,
    val value: T,
) {
    override fun toString(): String = "MenuItemState(available=$isAvailable, value=<${value.hashCode()}>)"
}

sealed interface MenuItemAction<T> {
    data class SetValue<T>(
        val value: T,
    ) : MenuItemAction<T> {
        override fun toString() = "MenuItemAction.SetValue(<${value.hashCode()}>)"
    }
}

abstract class MenuItemViewModel<T>(
    tag: String,
    initialValue: T,
) : AppViewModel<MenuItemAction<T>, MenuItemState<T>, Unit>(
        TAG = tag,
        initialState = MenuItemState(isAvailable = false, value = initialValue),
    ) {
    abstract val isAvailable: Flow<Boolean>

    protected abstract val value: Flow<T>

    protected abstract suspend fun writeValue(new: T): Boolean

    fun onRequestValueChange(new: T) {
        send(MenuItemAction.SetValue(new))
    }

    final override fun SubscriptionScope.onSubscribed() {
        value.subscribe {
            state.copy(value = it).update()
        }
        isAvailable.subscribe {
            state.copy(isAvailable = it).update()
        }
    }

    final override fun onAction(action: MenuItemAction<T>) {
        vmScope.launch {
            when (action) {
                is MenuItemAction.SetValue -> {
                    if (writeValue(action.value)) {
                        state.copy(value = action.value).update()
                    }
                }
            }
        }
    }
}
