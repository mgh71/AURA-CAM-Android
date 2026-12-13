package com.auracam.data.onvif

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import io.github.hyeonmo.client.OnvifClient
import io.github.hyeonmo.models.Device
import io.github.hyeonmo.models.OnvifDevice
import com.auracam.domain.camera.CameraAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.function.Consumer
import java.net.InetAddress

/** Local ONVIF implementation. Device feature support is still decided by the camera's replies. */
class OnvifCameraAdapter(context: Context) : CameraAdapter {
    private val appContext = context.applicationContext
    private val found = linkedMapOf<String, Device>()
    private var client: OnvifDevice? = null
    private var user = ""
    private var secret = ""
    private var eventSession: Any? = null
    private val savedPositions = linkedMapOf<String, Any>()

    override suspend fun discover(): List<String> = withContext(Dispatchers.IO) {
        val wifi = appContext.getSystemService(WifiManager::class.java)
        val lock = wifi.createMulticastLock("AuraCamOnvifDiscovery").apply { setReferenceCounted(false); acquire() }
        try {
            val devices = OnvifClient.discover(10_000).get(12, TimeUnit.SECONDS)
            synchronized(found) {
                found.clear()
                devices.forEach { device -> found[device.getHostName()] = device }
                found.keys.toList()
            }
        } finally {
            if (lock.isHeld) lock.release()
        }
    }

    override suspend fun connect(host: String, username: String, password: String): String = withContext(Dispatchers.IO) {
        require(host.isNotBlank()) { "Enter the camera's local IP address or select a discovered camera." }
        require(username.isNotBlank()) { "Enter the camera's ONVIF username." }
        require(password.isNotBlank()) { "Enter the camera's ONVIF password." }
        val device = synchronized(found) { found[host] }
        val endpointHost = if (device != null) device.getHostName() else (Uri.parse(host).host ?: "")
        val address = InetAddress.getByName(endpointHost)
        require(address.isSiteLocalAddress || address.isLinkLocalAddress) { "For safety, connect to a private LAN address (including through your VPN). Do not use a public forwarded camera address." }
        val connectAddress = if (device != null) device.getHostName() else {
            require(host.startsWith("http://") || host.startsWith("https://")) { "Enter the full ONVIF service URL or choose a discovered camera." }
            val uri = Uri.parse(host)
            val port = if (uri.port >= 0) ":${uri.port}" else ""
            "${uri.scheme}://${uri.host}$port"
        }
        val builder = OnvifClient.connect(connectAddress)
        val connected = builder.credentials(username, password).buildAsync().get(20, TimeUnit.SECONDS)
        val profile = connected.media().getMediaProfiles().get(10, TimeUnit.SECONDS)
            .firstOrNull()
            ?: error("ONVIF connected, but the camera returned no video profile.")
        val rawStream = connected.media().getMediaStreamURI(profile).get(10, TimeUnit.SECONDS).toString()
        client = connected
        user = username
        secret = password
        addRtspCredentials(rawStream)
    }

    private fun addRtspCredentials(raw: String): String {
        val uri = Uri.parse(raw)
        require(uri.scheme.equals("rtsp", ignoreCase = true) && uri.host != null) {
            "The camera returned an invalid RTSP stream address."
        }
        val port = if (uri.port >= 0) ":${uri.port}" else ""
        val authority = "${Uri.encode(user)}:${Uri.encode(secret)}@${uri.host}$port"
        return uri.buildUpon().encodedAuthority(authority).build().toString()
    }

    override suspend fun move(direction: String) { onIo {
        val ptz = requireClient().ptz()
        val move = ptz.javaClass.methods.firstOrNull { it.name == "move" && it.parameterCount == 1 }
            ?: error("This ONVIF camera client has no continuous move operation.")
        val enumType = move.parameterTypes[0]
        val directionValue = enumType.enumConstants?.firstOrNull { (it as Enum<*>).name.equals(direction, true) }
            ?: error("Unsupported PTZ direction: $direction")
        await(move.invoke(ptz, directionValue))
    } }

    override suspend fun stop() { onIo {
        val ptz = requireClient().ptz()
        val stop = ptz.javaClass.methods.firstOrNull { it.name == "stop" && it.parameterCount == 0 }
            ?: error("This camera's ONVIF client has no stop operation.")
        await(stop.invoke(ptz))
    } }

    override suspend fun savePosition(name: String) = onIo {
        val ptz = requireClient().ptz()
        val get = ptz.javaClass.methods.firstOrNull { it.name == "getPosition" && it.parameterCount == 0 }
            ?: error("The camera does not expose an ONVIF PTZ position read operation.")
        val position = await(get.invoke(ptz)) ?: error("The camera did not return a PTZ position.")
        synchronized(savedPositions) { savedPositions[name] = position }
    }

    override suspend fun goToPosition(name: String) { onIo {
        val position = synchronized(savedPositions) { savedPositions[name] }
            ?: error("Saved position not found. Save it again after reconnecting.")
        val ptz = requireClient().ptz()
        val move = ptz.javaClass.methods.firstOrNull {
            it.name == "absoluteMove" && it.parameterCount == 1 && it.parameterTypes[0].isInstance(position)
        } ?: error("The camera does not support ONVIF absolute PTZ moves.")
        await(move.invoke(ptz, position))
    } }

    override suspend fun startMotionEvents(onMotion: () -> Unit) { onIo {
        val events = requireClient().event()
        val subscribe = events.javaClass.methods.firstOrNull { it.name == "subscribe" && it.parameterCount == 2 }
            ?: error("ONVIF event subscription is unavailable in this client.")
        val callback = Consumer<Any> { event ->
            try {
                val related = event.javaClass.methods.firstOrNull { it.name == "isMotionRelated" && it.parameterCount == 0 }?.invoke(event) as? Boolean ?: false
                val active = event.javaClass.methods.firstOrNull { it.name == "isMotionActive" && it.parameterCount == 0 }?.invoke(event) as? Boolean ?: false
                if (related && active) onMotion()
            } catch (_: Exception) { }
        }
        eventSession = await(subscribe.invoke(events, "tns1:VideoSource/MotionAlarm", callback))
    } }

    override suspend fun stopMotionEvents() { onIo {
        val session = eventSession ?: return@onIo
        val unsubscribe = session.javaClass.methods.firstOrNull { it.name == "unsubscribe" && it.parameterCount == 0 }
            ?: error("This ONVIF event session cannot be stopped.")
        await(unsubscribe.invoke(session))
        eventSession = null
    } }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        try { stopMotionEvents() } catch (_: Exception) { }
        client = null
        user = ""
        secret = ""
        synchronized(savedPositions) { savedPositions.clear() }
    }

    private fun requireClient() = client ?: error("Connect to the camera first.")

    private suspend fun <T> onIo(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun await(value: Any?): Any? = when (value) {
        is CompletableFuture<*> -> value.get(10, TimeUnit.SECONDS)
        else -> value
    }
}
