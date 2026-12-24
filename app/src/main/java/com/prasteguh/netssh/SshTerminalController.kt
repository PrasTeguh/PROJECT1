package com.prasteguh.netssh

import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.Session
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns one interactive PTY shell. All blocking SSH operations and reads run off the UI thread.
 */
class SshTerminalController private constructor(
    private val session: Session,
    private val channel: ChannelShell,
    private val input: InputStream,
    private val output: OutputStream,
    private val onOutput: (String) -> Unit,
    private val onClosed: (String?) -> Unit
) : Closeable {
    private val closed = AtomicBoolean(false)
    private val writeLock = Any()

    fun send(text: String) {
        check(!closed.get()) { "SSH terminal is disconnected." }
        synchronized(writeLock) {
            output.write(text.toByteArray(Charsets.UTF_8))
            output.flush()
        }
    }

    fun sendLine(command: String) = send("$command\n")

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        try { output.close() } catch (_: Exception) { }
        try { input.close() } catch (_: Exception) { }
        try { channel.disconnect() } catch (_: Exception) { }
        try { session.disconnect() } catch (_: Exception) { }
    }

    val isConnected: Boolean
        get() = !closed.get() && session.isConnected && channel.isConnected && !channel.isClosed

    private fun readLoop() {
        val buffer = ByteArray(4096)
        var reason: String? = null
        try {
            while (!closed.get()) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) onOutput(String(buffer, 0, count, Charsets.UTF_8))
            }
        } catch (error: Exception) {
            if (!closed.get()) reason = error.message?.take(160) ?: "SSH terminal stream ended."
        } finally {
            val wasOpen = closed.compareAndSet(false, true)
            try { output.close() } catch (_: Exception) { }
            try { input.close() } catch (_: Exception) { }
            try { channel.disconnect() } catch (_: Exception) { }
            try { session.disconnect() } catch (_: Exception) { }
            if (wasOpen) onClosed(reason)
        }
    }

    companion object {
        fun open(
            session: Session,
            onOutput: (String) -> Unit,
            onClosed: (String?) -> Unit
        ): SshTerminalController {
            require(session.isConnected) { "SSH session is not connected." }
            val channel = session.openChannel("shell") as ChannelShell
            try {
                channel.setPty(true)
                channel.setPtyType("xterm-256color", 100, 30, 0, 0)
                val input = channel.inputStream
                val output = channel.outputStream
                channel.connect(15_000)
                val controller = SshTerminalController(
                    session, channel, input, output, onOutput, onClosed
                )
                Thread({ controller.readLoop() }, "NetSSH-terminal-reader").apply {
                    isDaemon = true
                    start()
                }
                return controller
            } catch (error: Exception) {
                channel.disconnect()
                session.disconnect()
                throw error
            }
        }
    }
}
