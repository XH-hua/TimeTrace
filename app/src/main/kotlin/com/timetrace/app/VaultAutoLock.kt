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
 * 0.9.1: the vault is unlocked for one visit only. Two triggers force re-authentication:
 *
 *  - leaving the privacy pages (handled in [com.timetrace.app.AppShell], where the route is
 *    known); and
 *  - the app going to the background at all — switching to another app from the privacy page
 *    and coming back asks for the fingerprint again. The old 5-minute idle window silently
 *    kept the key warm while the user was somewhere else, which is exactly the window this
 *    closes.
 *
 * ON_START still calls autoLockIfIdle as a belt-and-braces check for the case where the
 * process was frozen without a matching ON_STOP.
 */
@Composable
fun VaultAutoLock(vault: VaultRepository) {
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> scope.launch { vault.autoLockIfIdle() }
                // A fingerprint prompt is often a separate window, so the Activity really does
                // stop while it is up. Locking there would wipe the key that enrollment is
                // about to wrap; the screen tells the vault which prompts it opened.
                Lifecycle.Event.ON_STOP -> if (!vault.isAuthPromptActive) vault.lock()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}
