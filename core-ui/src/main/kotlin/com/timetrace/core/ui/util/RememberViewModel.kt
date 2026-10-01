package com.timetrace.core.ui.util

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/**
 * Builds a ViewModel from plain constructor arguments. The app has no DI framework, so
 * screens hand their repositories to the ViewModel through this helper.
 */
@Composable
inline fun <reified VM : ViewModel> rememberViewModel(
    key: String? = null,
    noinline create: () -> VM
): VM = viewModel(
    key = key,
    factory = viewModelFactory { initializer { create() } }
)
