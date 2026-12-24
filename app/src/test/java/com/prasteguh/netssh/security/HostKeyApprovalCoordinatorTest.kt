package com.prasteguh.netssh.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class HostKeyApprovalCoordinatorTest {
    private val prompt = HostKeyPrompt(
        host = "192.0.2.10:22",
        algorithm = "ssh-ed25519",
        fingerprint = "SHA256:test-fingerprint"
    )

    @Test
    fun explicitApprovalReturnsTrue() {
        val coordinator = HostKeyApprovalCoordinator(timeoutSeconds = 3)
        val executor = Executors.newSingleThreadExecutor()
        try {
            val result = executor.submit<Boolean> { coordinator.approve(prompt) }
            awaitPrompt(coordinator)
            coordinator.resolve(true)
            assertTrue(result.get(2, TimeUnit.SECONDS))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun explicitRejectionReturnsFalse() {
        val coordinator = HostKeyApprovalCoordinator(timeoutSeconds = 3)
        val executor = Executors.newSingleThreadExecutor()
        try {
            val result = executor.submit<Boolean> { coordinator.approve(prompt) }
            awaitPrompt(coordinator)
            coordinator.resolve(false)
            assertFalse(result.get(2, TimeUnit.SECONDS))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun missingUserDecisionFailsClosedOnTimeout() {
        val coordinator = HostKeyApprovalCoordinator(timeoutSeconds = 1)
        assertFalse(coordinator.approve(prompt))
    }

    private fun awaitPrompt(coordinator: HostKeyApprovalCoordinator) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
        while (coordinator.pendingPrompt.value == null && System.nanoTime() < deadline) {
            Thread.sleep(10)
        }
        assertTrue("Prompt was not published", coordinator.pendingPrompt.value != null)
    }
}
