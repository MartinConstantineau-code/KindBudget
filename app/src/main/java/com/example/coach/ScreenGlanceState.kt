package com.example.coach

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Represents a user-consented screen snapshot captured via Android MediaProjection
 * or shared directly to Calm Coach, paired with on-device ML Kit OCR text.
 */
data class ScreenGlanceSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap?,
    val ocrText: String,
    val sourceLabel: String = "Live Screen Glance",
    val capturedAtMillis: Long = System.currentTimeMillis()
)

/**
 * In-memory reactive bridge between [ScreenGlanceService], Android Share intents,
 * and Calm Coach chat UI. Bitmaps stay strictly in device memory until the user
 * chooses to ask Calm Coach about them or clears the snapshot.
 */
object ScreenGlanceStateHolder {

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _latestSnapshot = MutableStateFlow<ScreenGlanceSnapshot?>(null)
    val latestSnapshot: StateFlow<ScreenGlanceSnapshot?> = _latestSnapshot.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    fun setSessionActive(active: Boolean) {
        _isSessionActive.value = active
        if (!active) {
            _isCapturing.value = false
        }
    }

    fun setCapturing(capturing: Boolean) {
        _isCapturing.value = capturing
    }

    fun updateSnapshot(snapshot: ScreenGlanceSnapshot) {
        _latestSnapshot.value = snapshot
        _isCapturing.value = false
        _statusNotice.value = null
    }

    fun clearSnapshot() {
        _latestSnapshot.value = null
    }

    fun setStatusNotice(notice: String?) {
        _statusNotice.value = notice
        if (notice != null) {
            _isCapturing.value = false
        }
    }

    fun resetAll() {
        _isSessionActive.value = false
        _isCapturing.value = false
        _latestSnapshot.value = null
        _statusNotice.value = null
    }
}
