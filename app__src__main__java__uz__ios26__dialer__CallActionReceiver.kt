package uz.ios26.dialer

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DECLINE) CallManager.reject()
        context.getSystemService(NotificationManager::class.java).cancel(CallService.NOTIF_ID)
    }

    companion object { const val ACTION_DECLINE = "uz.ios26.dialer.DECLINE" }
}
