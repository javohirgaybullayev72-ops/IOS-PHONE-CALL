package uz.ios26.dialer

import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone

data class Contact(val name: String, val number: String, val starred: Boolean)
data class CallItem(val number: String, val name: String?, val type: Int, val date: Long, val duration: Long)

fun digits(s: String) = s.filter(Char::isDigit)

object Repo {
    fun contacts(ctx: Context): List<Contact> = try {
        val out = mutableListOf<Contact>()
        ctx.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER, Phone.STARRED),
            null, null, "${Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
        )?.use { c ->
            while (c.moveToNext()) {
                out.add(Contact(c.getString(0) ?: "", c.getString(1) ?: "", c.getInt(2) == 1))
            }
        }
        out.distinctBy { it.name + digits(it.number) }
    } catch (e: Exception) {
        emptyList()
    }

    fun calls(ctx: Context): List<CallItem> = try {
        val out = mutableListOf<CallItem>()
        ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
                CallLog.Calls.DATE, CallLog.Calls.DURATION
            ),
            null, null, "${CallLog.Calls.DATE} DESC"
        )?.use { c ->
            var n = 0
            while (c.moveToNext() && n < 150) {
                out.add(CallItem(c.getString(0) ?: "", c.getString(1), c.getInt(2), c.getLong(3), c.getLong(4)))
                n++
            }
        }
        out
    } catch (e: Exception) {
        emptyList()
    }

    fun nameOf(list: List<Contact>, number: String): String? {
        val d = digits(number)
        if (d.length < 5) return null
        return list.firstOrNull { digits(it.number).takeLast(9) == d.takeLast(9) }?.name
    }
}

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("p", 0)
    private fun blocked(c: Context): Set<String> = sp(c).getStringSet("b", emptySet()) ?: emptySet()

    fun isBlocked(c: Context, n: String): Boolean {
        val d = digits(n)
        return d.isNotEmpty() && blocked(c).any { it.takeLast(9) == d.takeLast(9) }
    }

    /** true = endi bloklangan */
    fun toggle(c: Context, n: String): Boolean {
        val d = digits(n)
        val s = blocked(c).toMutableSet()
        val removed = s.removeAll { it.takeLast(9) == d.takeLast(9) }
        if (!removed) s.add(d)
        sp(c).edit().putStringSet("b", s).apply()
        return !removed
    }
}
