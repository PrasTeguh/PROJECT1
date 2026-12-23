package com.prasteguh.netssh.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Bridges JSch's synchronous UserInfo callback to a user-visible Compose dialog.
 * Call approve() only from a background SSH connection thread.
 */
class HostKeyApprovalCoordinator(
    private val timeoutSeconds: Long = 120
) : HostKeyApproval {
    private val lock = Any()
    private val _pendingPrompt = MutableStateFlow<HostKeyPrompt?>(null)
    val pendingPrompt: StateFlow<HostKeyPrompt?> = _pendingPrompt

    private var pendingDecision: CompletableFuture<Boolean>? = null

    override fun approve(prompt: HostKeyPrompt): Boolean {
        val decision = CompletableFuture<Boolean>()
        synchronized(lock) {
            // Fail closed if another trust prompt is already awaiting a decision.
            if (pendingDecision != null) return false
            pendingDecision = decision
            _pendingPrompt.value = prompt
        }

        return try {
            decision.get(timeoutSeconds, TimeUnit.SECONDS)
        } catch (_: Exception) {
            false
        } finally {
            synchronized(lock) {
                if (pendingDecision === decision) {
                    pendingDecision = null
                    _pendingPrompt.value = null
                }
            }
        }
    }

    /** Resolves the currently displayed prompt. Safe to call from the UI thread. */
    fun resolve(approved: Boolean) {
        synchronized(lock) {
            pendingDecision?.complete(approved)
        }
    }
}
