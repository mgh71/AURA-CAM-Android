package com.auracam.data.demo

import com.auracam.domain.camera.*

/** Explicit demo implementation. It never sends traffic to a camera. */
class DemoCameraAdapter : CameraAdapter {
    override suspend fun discover() = CameraCapabilities()
    override suspend fun connect(endpoint: CameraEndpoint) = ConnectionResult.Unavailable("Demo mode: camera protocol not configured")
    override suspend fun move(pan: Float, tilt: Float, zoom: Float) = Unit
    override suspend fun stop() = Unit
    override suspend fun goToPreset(id: String) = Unit
    override suspend fun savePreset(name: String) = PresetResult.Unavailable("Demo mode")
    override suspend fun setContinuousRecording(enabled: Boolean) = Unit
    override suspend fun addEventMarker(kind: MotionKind, timestampMillis: Long) = Unit
    override suspend fun setAutoTracking(enabled: Boolean, kinds: Set<MotionKind>) = Unit
    override suspend fun runPatrol(presets: List<PatrolStop>) = Unit
}
