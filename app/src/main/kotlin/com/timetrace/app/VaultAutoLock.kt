package com.timetrace.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.timetrace.core.data.security.VaultRepository
import kotlinx.coroutines.launch

/**
 * 隐私备忘录 · 自动上锁.
 *
 * Leaving the app records the moment; coming back asks the vault whether it has been in the
 * background longer than its idle window and locks it if so. Driving this from the
 * lifecycle rather than a running timer also covers process death: a cold start is simply
 * "very long in the background", and the vault starts locked anyway.
 */
@Composable
fun VaultAutoLock(vault: VaultRepository) {
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> scope.launch { vault.autoLockIfIdle() }
                Lifecycle.Event.ON_STOP -> vault.touch()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}
