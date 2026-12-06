package uz.ios26.dialer

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.compose.runtime.mutableStateOf

object CallManager {
    val call = mutableStateOf<Call?>(null)
    val state = mutableStateOf(Call.STATE_NEW)
    val muted = mutableStateOf(false)
    val speaker = mutableStateOf(false)
    var service: InCallService? = null

    private val cb = object : Call.Callback() {
        override fun onStateChanged(c: Call, s: Int) {
            if (c == call.value) state.value = s
        }
    }

    fun set(c: Call) {
        call.value?.unregisterCallback(cb)
        call.value = c
        state.value = c.state
        muted.value = false
        speaker.value = false
        c.registerCallback(cb)
    }

    fun clear(c: Call) {
        c.unregisterCallback(cb)
        if (call.value == c) call.value = null
    }

    fun number(): String = call.value?.details?.handle?.schemeSpecificPart ?: ""
    fun answer() { call.value?.answer(VideoProfile.STATE_AUDIO_ONLY) }
    fun reject() { call.value?.reject(false, null) }
    fun hangup() { call.value?.disconnect() }
    fun hold(on: Boolean) { if (on) call.value?.hold() else call.value?.unhold() }

    fun mute(on: Boolean) { muted.value = on; service?.setMuted(on) }
    fun speaker(on: Boolean) {
        speaker.value = on
        service?.setAudioRoute(if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE)
    }

    fun dtmf(ch: Char) {
        call.value?.playDtmfTone(ch)
        call.value?.stopDtmfTone()
    }
}
