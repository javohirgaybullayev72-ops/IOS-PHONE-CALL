package uz.ios26.dialer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.Intent
import android.os.Build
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
        Recorder.stop()
        getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
    }

    private fun notifyIncoming(num: String) {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel("calls", "Qo'ng'iroqlar", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(null, null) // ringtone ni tizimning o'zi chaladi
        nm.createNotificationChannel(ch)

        val found: String? = try {
            Repo.nameOf(Repo.contacts(this), num)
        } catch (e: Exception) {
            null
        }
        val name: String = found ?: num.ifBlank { "Noma'lum raqam" }

        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, InCallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags
        )
        val b = Notification.Builder(this, "calls")
            .setSmallIcon(R.drawable.ic_stat)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)

        if (Build.VERSION.SDK_INT >= 31) {
            val answer = PendingIntent.getActivity(
                this, 1,
                Intent(this, InCallActivity::class.java)
                    .putExtra(InCallActivity.EXTRA_ANSWER, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                flags
            )
            val decline = PendingIntent.getBroadcast(
                this, 2,
                Intent(this, CallActionReceiver::class.java)
                    .setAction(CallActionReceiver.ACTION_DECLINE)
                    .setPackage(packageName),
                flags
            )
            val person = Person.Builder().setName(name).setImportant(true).build()
            b.setStyle(Notification.CallStyle.forIncomingCall(person, decline, answer))
        } else {
            b.setContentTitle(name).setContentText("Kiruvchi qo'ng'iroq")
        }
        nm.notify(NOTIF_ID, b.build())
    }

    companion object { const val NOTIF_ID = 77 }
}
