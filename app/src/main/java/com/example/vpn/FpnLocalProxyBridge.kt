package com.example.vpn

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Localhost HTTP/HTTPS CONNECT proxy bridge forwarding traffic over TLS to a Mozilla/Fastly
 * IP Protection edge node authenticated with a short-lived Guardian ProxyPass JWT.
 */
class FpnLocalProxyBridge(
    private val upstreamHost: String,
    private val upstreamPort: Int,
    private val proxyBearerToken: String,
    val localPort: Int = DEFAULT_LOCAL_PORT
) {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool()
    private val rxBytes = AtomicLong(0L)
    private val txBytes = AtomicLong(0L)

    fun totalRxBytes(): Long = rxBytes.get()
    fun totalTxBytes(): Long = txBytes.get()
    fun isRunning(): Boolean = running.get()

    fun start() {
        if (!running.compareAndSet(false, true)) return
        val ss = ServerSocket(localPort, 50, InetAddress.getByName("127.0.0.1"))
        serverSocket = ss
        executor.execute {
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                executor.execute { handleClient(client) }
            }
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        runCatching { serverSocket?.close() }
        serverSocket = null
        executor.shutdownNow()
    }

    private fun handleClient(client: Socket) {
        var upstream: SSLSocket? = null
        try {
            client.soTimeout = 30_000
            val clientIn = BufferedInputStream(client.getInputStream())
            val clientOut = BufferedOutputStream(client.getOutputStream())

            val firstLine = readAsciiLine(clientIn) ?: return
            val parts = firstLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val target = parts[1]

            // Drain client request headers
            val headers = mutableListOf<String>()
            while (true) {
                val line = readAsciiLine(clientIn) ?: break
                if (line.isEmpty()) break
                if (!line.startsWith("Proxy-Authorization:", ignoreCase = true)) {
                    headers.add(line)
                }
            }

            upstream = (SSLSocketFactory.getDefault().createSocket(upstreamHost, upstreamPort) as SSLSocket).apply {
                soTimeout = 30_000
                startHandshake()
            }
            val upIn = BufferedInputStream(upstream.getInputStream())
            val upOut = BufferedOutputStream(upstream.getOutputStream())

            val reqBuilder = StringBuilder()
            reqBuilder.append("$firstLine\r\n")
            headers.forEach { reqBuilder.append("$it\r\n") }
            if (proxyBearerToken.isNotBlank()) {
                reqBuilder.append("Proxy-Authorization: Bearer $proxyBearerToken\r\n")
            }
            reqBuilder.append("\r\n")
            val reqBytes = reqBuilder.toString().toByteArray(Charsets.ISO_8859_1)
            upOut.write(reqBytes)
            upOut.flush()
            txBytes.addAndGet(reqBytes.size.toLong())

            if (method.equals("CONNECT", ignoreCase = true)) {
                // Forward upstream CONNECT response line & headers to client
                val statusLine = readAsciiLine(upIn) ?: return
                clientOut.write("$statusLine\r\n".toByteArray(Charsets.ISO_8859_1))
                while (true) {
                    val h = readAsciiLine(upIn) ?: break
                    clientOut.write("$h\r\n".toByteArray(Charsets.ISO_8859_1))
                    if (h.isEmpty()) break
                }
                clientOut.flush()
                if (!statusLine.contains("200")) return
            }

            // Bidirectional raw tunnel relay
            val t1 = executor.submit { pipe(clientIn, upOut, txBytes) }
            pipe(upIn, clientOut, rxBytes)
            runCatching { t1.get() }
        } catch (_: Exception) {
            // Connection closed cleanly or upstream rejected token
        } finally {
            runCatching { upstream?.close() }
            runCatching { client.close() }
        }
    }

    private fun pipe(input: InputStream, output: OutputStream, counter: AtomicLong) {
        val buf = ByteArray(16 * 1024)
        while (running.get()) {
            val read = runCatching { input.read(buf) }.getOrDefault(-1)
            if (read <= 0) break
            runCatching {
                output.write(buf, 0, read)
                output.flush()
            }.onFailure { break }
            counter.addAndGet(read.toLong())
        }
    }

    private fun readAsciiLine(input: InputStream): String? {
        val sb = StringBuilder()
        var prev = -1
        while (true) {
            val c = input.read()
            if (c == -1) return if (sb.isEmpty()) null else sb.toString()
            if (c == '\n'.code) {
                if (prev == '\r'.code && sb.isNotEmpty()) {
                    sb.deleteCharAt(sb.length - 1)
                }
                return sb.toString()
            }
            sb.append(c.toChar())
            prev = c
            if (sb.length > 8192) return sb.toString()
        }
    }

    companion object {
        const val DEFAULT_LOCAL_PORT = 10808
    }
}
