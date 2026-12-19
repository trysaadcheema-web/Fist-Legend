package com.fistlegend.game

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class NetMessage(
    val left: Boolean = false,
    val right: Boolean = false,
    val punch: Boolean = false,
    val kick: Boolean = false,
    val block: Boolean = false,
    val special: Boolean = false,
    val name: String = "",
    val charId: String = "",
    val ready: Boolean = false,
    val ping: Boolean = false,
    val grab: Boolean = false,
    val weapon: Boolean = false,
    val resultWinner: Int = 0,
    val jump: Boolean = false,
    val paused: Boolean = false
) {
    fun encode(): String = listOf(
        "FL1",
        if (left) 1 else 0,
        if (right) 1 else 0,
        if (punch) 1 else 0,
        if (kick) 1 else 0,
        if (block) 1 else 0,
        if (special) 1 else 0,
        name.replace("|", "_").replace("\n", " "),
        charId,
        if (ready) 1 else 0,
        if (ping) 1 else 0,
        if (grab) 1 else 0,
        if (weapon) 1 else 0,
        resultWinner.coerceIn(0, 2),
        if (jump) 1 else 0,
        if (paused) 1 else 0
    ).joinToString("|")

    companion object {
        const val PROTOCOL_VERSION = 1

        fun decode(s: String): NetMessage {
            val p = s.split("|")
            if (p.size < 11 || p[0] != "FL$PROTOCOL_VERSION") return NetMessage()
            return NetMessage(
                left = p[1] == "1",
                right = p[2] == "1",
                punch = p[3] == "1",
                kick = p[4] == "1",
                block = p[5] == "1",
                special = p[6] == "1",
                name = p[7],
                charId = p[8],
                ready = p[9] == "1",
                ping = p[10] == "1",
                grab = p.getOrNull(11) == "1",
                weapon = p.getOrNull(12) == "1",
                resultWinner = p.getOrNull(13)?.toIntOrNull()?.coerceIn(0, 2) ?: 0,
                jump = p.getOrNull(14) == "1",
                paused = p.getOrNull(15) == "1"
            )
        }
    }
}

interface NetLink {
    fun send(msg: NetMessage)
    fun readLatest(): NetMessage?
    fun close()
    fun isConnected(): Boolean
}

class TcpNetLink(private val socket: Socket) : NetLink {
    private val writer = DataOutputStream(socket.getOutputStream())
    private val reader = DataInputStream(socket.getInputStream())
    private val exec = Executors.newSingleThreadExecutor()
    @Volatile private var latest: NetMessage? = null
    private val alive = AtomicBoolean(true)

    init {
        exec.execute {
            try {
                while (alive.get()) {
                    latest = NetMessage.decode(reader.readUTF())
                }
            } catch (_: Exception) {
            } finally {
                alive.set(false)
            }
        }
    }

    @Synchronized override fun send(msg: NetMessage) {
        try { if (alive.get()) { writer.writeUTF(msg.encode()); writer.flush() } } catch (_: Exception) { alive.set(false) }
    }
    override fun readLatest(): NetMessage? = latest
    override fun close() { alive.set(false); try { socket.close() } catch (_: Exception) {}; exec.shutdownNow() }
    override fun isConnected(): Boolean = alive.get() && socket.isConnected && !socket.isClosed
}

class TcpHost {
    private var server: ServerSocket? = null
    @Volatile var link: TcpNetLink? = null
    @Volatile var error: String? = null
    val port = 8989

    fun start(onConnected: (TcpNetLink) -> Unit) {
        Thread {
            try {
                server = ServerSocket(port)
                val s = server!!.accept()
                val l = TcpNetLink(s)
                link = l
                onConnected(l)
            } catch (e: Exception) {
                error = e.message
            }
        }.start()
    }
    fun stop() { try { server?.close() } catch (_: Exception) {} }
}

fun tcpJoin(host: String, port: Int, onResult: (TcpNetLink?, String?) -> Unit) {
    Thread {
        try {
            val s = Socket(host, port)
            onResult(TcpNetLink(s), null)
        } catch (e: Exception) {
            onResult(null, e.message ?: "Connection failed")
        }
    }.start()
}

fun getLocalIp(): String {
    try {
        val ifaces = NetworkInterface.getNetworkInterfaces()
        for (iface in ifaces) {
            val addrs = iface.inetAddresses
            for (a in addrs) {
                if (!a.isLoopbackAddress && a is Inet4Address) return a.hostAddress ?: "0.0.0.0"
            }
        }
    } catch (_: Exception) {}
    return "0.0.0.0"
}

// Bluetooth
class BtNetLink(private val socket: BluetoothSocket) : NetLink {
    private val writer = DataOutputStream(socket.outputStream)
    private val reader = DataInputStream(socket.inputStream)
    private val exec = Executors.newSingleThreadExecutor()
    @Volatile private var latest: NetMessage? = null
    private val alive = AtomicBoolean(true)
    init {
        exec.execute {
            try {
                while (alive.get()) {
                    latest = NetMessage.decode(reader.readUTF())
                }
            } catch (_: Exception) {} finally { alive.set(false) }
        }
    }
    @Synchronized override fun send(msg: NetMessage) { try { if (alive.get()) { writer.writeUTF(msg.encode()); writer.flush() } } catch (_: Exception) { alive.set(false) } }
    override fun readLatest(): NetMessage? = latest
    override fun close() { alive.set(false); try { socket.close() } catch (_: Exception) {}; exec.shutdownNow() }
    override fun isConnected(): Boolean = alive.get()
}

object BtHelper {
    val APP_UUID: UUID = UUID.fromString("8ce255c0-200a-11e0-ac64-0800200c9a66")
    fun adapter(context: Context): BluetoothAdapter? {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return mgr?.adapter
    }
}

@SuppressLint("MissingPermission")
class BtHost(private val adapter: BluetoothAdapter) {
    private var server: BluetoothServerSocket? = null
    @Volatile var link: BtNetLink? = null
    @Volatile var error: String? = null
    fun start(onConnected: (BtNetLink) -> Unit) {
        Thread {
            try {
                server = adapter.listenUsingRfcommWithServiceRecord("FistLegend", BtHelper.APP_UUID)
                val s = server!!.accept()
                val l = BtNetLink(s)
                link = l
                onConnected(l)
            } catch (e: Exception) { error = e.message }
        }.start()
    }
    fun stop() { try { server?.close() } catch (_: Exception) {} }
}

@SuppressLint("MissingPermission")
fun btJoin(adapter: BluetoothAdapter, address: String, onResult: (BtNetLink?, String?) -> Unit) {
    Thread {
        try {
            val device = adapter.getRemoteDevice(address)
            val socket = device.createRfcommSocketToServiceRecord(BtHelper.APP_UUID)
            try { adapter.cancelDiscovery() } catch (_: Exception) {}
            socket.connect()
            onResult(BtNetLink(socket), null)
        } catch (e: Exception) {
            onResult(null, e.message ?: "Bluetooth connection failed")
        }
    }.start()
}
