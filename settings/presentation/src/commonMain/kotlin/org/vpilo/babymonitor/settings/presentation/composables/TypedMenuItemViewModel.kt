package org.vpilo.babymonitor.settings.presentation.composables

import org.vpilo.babymonitor.model.viewmodel.AppViewModel

data class BooleanMenuItemState(
    val isAvailable: Boolean,
    val value: Boolean,
) {
    override fun toString(): String = "BooleanMenuItemState(available=$isAvailable, value=<${value.hashCode()}>)"
}

sealed interface BooleanMenuItemAction {
    data class SetValue(
        val value: Boolean,
    ) : BooleanMenuItemAction {
        override fun toString() = "BooleanMenuItemAction.SetValue(<${value.hashCode()}>)"
    }
}

abstract class BooleanMenuItemViewModel(
    tag: String,
) : AppViewModel<BooleanMenuItemAction, BooleanMenuItemState, Unit>(
    TAG = tag,
    initialState = BooleanMenuItemState(isAvailable = false, value = false),
) {
    abstract fun readValue(): Boolean

    final override fun SubscriptionScope.onSubscribed() {
        state.copy(isAvailable = true, value = readValue()).update()
    }

    final override fun onAction(action: BooleanMenuItemAction) {
        when (action) {
            is BooleanMenuItemAction.SetValue -> {
                state.copy(value = action.value).update()
            }
        }
    }
}


data class MultipleChoiceMenuItemState(
    val isAvailable: Boolean,
    val value: String,
    val values: List<String>,
) {
    override fun toString(): String =
        "MultipleChoiceMenuItemState(available=$isAvailable, value=<${value.hashCode()}>, size=${values.size})"
}

sealed interface MultipleChoiceMenuItemAction {
    data class SetValue(
        val value: String,
    ) : MultipleChoiceMenuItemAction {
        override fun toString() = "MultipleChoiceMenuItemAction.SetValue(<${value.hashCode()}>)"
    }
}

abstract class MultipleChoiceMenuItemViewModel(
    tag: String,
) : AppViewModel<MultipleChoiceMenuItemAction, MultipleChoiceMenuItemState, Unit>(
    TAG = tag,
    initialState = MultipleChoiceMenuItemState(isAvailable = false, value = String(), values = emptyList()),
) {
    abstract fun readValue(): String
    abstract fun readValues(): List<String>

    final override fun SubscriptionScope.onSubscribed() {
        state.copy(isAvailable = true, value = readValue(), values = readValues()).update()
    }

    final override fun onAction(action: MultipleChoiceMenuItemAction) {
        when (action) {
            is MultipleChoiceMenuItemAction.SetValue -> {
                state.copy(value = action.value).update()
            }
        }
    }
}
