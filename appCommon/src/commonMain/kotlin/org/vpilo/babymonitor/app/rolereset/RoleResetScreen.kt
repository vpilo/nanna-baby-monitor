package org.vpilo.babymonitor.app.rolereset

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.vpilo.babymonitor.presentation.composables.LoadingBox

// Used to stop using a role, to come back to the role selection screen.
@Composable
fun RoleResetScreen(
    modifier: Modifier = Modifier,
    onCompleted: () -> Unit,
    viewModel: RoleResetScreenViewModel = koinViewModel(),
) {
    // Keep the VM subscribed.
    viewModel.stateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel.effectsFlow) {
        viewModel.effectsFlow.collect { effect ->
            when (effect) {
                is RoleResetScreenEffect.Reset -> onCompleted()
            }
        }
    }

    LoadingBox(modifier)
}
