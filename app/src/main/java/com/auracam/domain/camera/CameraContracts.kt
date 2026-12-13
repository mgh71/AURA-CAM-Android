package com.auracam.domain.camera

/** Camera wire protocols are intentionally not guessed. Implement only after a verified spec/SDK. */
interface CameraAdapter {
    suspend fun discover(): CameraCapabilities
    suspend fun connect(endpoint: CameraEndpoint): ConnectionResult
    suspend fun move(pan: Float, tilt: Float, zoom: Float)
    suspend fun stop()
    suspend fun goToPreset(id: String)
    suspend fun savePreset(name: String): PresetResult
    suspend fun setContinuousRecording(enabled: Boolean)
    suspend fun addEventMarker(kind: MotionKind, timestampMillis: Long)
    suspend fun setAutoTracking(enabled: Boolean, kinds: Set<MotionKind>)
    suspend fun runPatrol(presets: List<PatrolStop>)
}
data class CameraEndpoint(val host: String, val port: Int? = null, val encrypted: Boolean = true)
data class CameraCapabilities(val liveVideo: Support = Support.UNKNOWN, val ptz: Support = Support.UNKNOWN, val presets: Support = Support.UNKNOWN, val patrol: Support = Support.UNKNOWN, val recording: Support = Support.UNKNOWN, val motionEvents: Support = Support.UNKNOWN, val autoTracking: Support = Support.UNKNOWN)
enum class Support { YES, NO, UNKNOWN }
enum class MotionKind { GENERAL_MOTION, PERSON, VEHICLE, ANIMAL }
data class PatrolStop(val presetId: String, val dwellMinutes: Int)
sealed interface ConnectionResult { data class Connected(val transport: String) : ConnectionResult; data class Unavailable(val reason: String) : ConnectionResult }
sealed interface PresetResult { data class Saved(val id: String) : PresetResult; data class Unavailable(val reason: String) : PresetResult }
