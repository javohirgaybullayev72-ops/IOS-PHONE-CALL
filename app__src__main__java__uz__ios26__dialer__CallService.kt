package uz.ios26.dialer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class CallService : InCallService() {

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.service = this
        val num = call.details.handle?.schemeSpecificPart ?: ""

        if (call.state == Call.STATE_RINGING && Prefs.isBlocked(this, num)) {
            call.reject(false, null)
            return
        }
        CallManager.set(call)
        val nm = getSystemService(NotificationManager::class.java)

        if (call.state == Call.STATE_RINGING) {
            call.registerCallback(object : Call.Callback() {
                override fun onStateChanged(c: Call, state: Int) {
                    if (state != Call.STATE_RINGING) nm.cancel(NOTIF_ID)
                }
            })
            notifyIncoming(num)
        } else {
            startActivity(
                Intent(this, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.clear(call)
        getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    private fun notifyIncoming(num: String) {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel("calls", "Qo'ng'iroqlar", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(null, null) // ringtone ni tizimning o'zi chaladi
        nm.createNotificationChannel(ch)

        val name = try {
            Repo.nameOf(Repo.contacts(this), num)
        } catch (e: Exception) {
            null
        }
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, InCallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, "calls")
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(name ?: num.ifBlank { "Noma'lum raqam" })
            .setContentText("Kiruvchi qo'ng'iroq")
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()
        nm.notify(NOTIF_ID, n)
    }

    companion object { const val NOTIF_ID = 77 }
}
