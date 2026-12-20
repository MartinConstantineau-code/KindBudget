package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import com.example.R
import com.example.finance.CanadianLocale
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant
import java.time.ZoneId

data class SafeToSpendWidgetSnapshot(val safeToSpendFormatted: String, val subtitle: String)

object SafeToSpendWidgetStore {
    private const val PREFS_NAME = "kindbudget_safe_to_spend_widget"
    private const val MAX_AGE_MILLIS = 60 * 60 * 1000L

    fun update(context: Context, userId: String, safeToSpendToday: Double,
               remainingThisMonth: Double, daysLeftInMonth: Int,
               nowMillis: Long = System.currentTimeMillis()) {
        if (!safeToSpendToday.isFinite() || !remainingThisMonth.isFinite() ||
            userId != signedInUid()) {
            clear(context)
            return
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            clear()
            putString("owner", userId)
            putLong("confirmedAt", nowMillis)
            putString("safe_amount", CanadianLocale.formatCurrency(safeToSpendToday.coerceAtLeast(0.0)))
        }
        SafeToSpendWidgetProvider.refreshAll(context)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { clear() }
        SafeToSpendWidgetProvider.refreshAll(context)
    }

    private fun signedInUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    internal fun isFresh(owner: String?, current: String?, at: Long, now: Long): Boolean {
        if (owner.isNullOrBlank() || owner != current || at <= 0 || at > now || now - at >= MAX_AGE_MILLIS) return false
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(at).atZone(zone).toLocalDate() == Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    }

    fun read(context: Context): SafeToSpendWidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val at = prefs.getLong("confirmedAt", 0L)
        if (!isFresh(prefs.getString("owner", null), signedInUid(), at, System.currentTimeMillis())) {
            return SafeToSpendWidgetSnapshot("—", context.getString(R.string.widget_default_subtitle))
        }
        val amount = prefs.getString("safe_amount", null)
            ?: return SafeToSpendWidgetSnapshot("—", context.getString(R.string.widget_default_subtitle))
        val time = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(at))
        return SafeToSpendWidgetSnapshot(amount, context.getString(R.string.reliability_widget_synced_at, time))
    }

    fun requestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return manager.requestPinAppWidget(ComponentName(context, SafeToSpendWidgetProvider::class.java), null, null)
    }
}
