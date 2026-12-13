package com.auracam.data.demo

import com.auracam.domain.camera.CameraAdapter

/** Compatibility mock for older checkouts; it never pretends to control a camera. */
class DemoCameraAdapter : CameraAdapter {
    override suspend fun discover(): List<String> = emptyList()
    override suspend fun connect(host: String, username: String, password: String): String =
        error("Demo mode has no camera connection. Use the ONVIF adapter with a verified device.")
    override suspend fun move(direction: String) = unavailable()
    override suspend fun stop() = unavailable()
    override suspend fun savePosition(name: String) = unavailable()
    override suspend fun goToPosition(name: String) = unavailable()
    override suspend fun startMotionEvents(onMotion: () -> Unit) = unavailable()
    override suspend fun stopMotionEvents() = Unit
    override suspend fun disconnect() = Unit

    private fun unavailable(): Nothing = error("Demo mode does not send camera commands.")
}
