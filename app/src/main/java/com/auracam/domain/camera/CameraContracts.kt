package com.auracam.domain.camera

/** Use-case boundary: implement only protocol operations that can be verified against a device. */
interface CameraAdapter {
    suspend fun discover(): List<String>
    suspend fun connect(host: String, username: String, password: String): String
    suspend fun move(direction: String)
    suspend fun stop()
    suspend fun savePosition(name: String)
    suspend fun goToPosition(name: String)
    suspend fun startMotionEvents(onMotion: () -> Unit)
    suspend fun stopMotionEvents()
    suspend fun disconnect()
}
