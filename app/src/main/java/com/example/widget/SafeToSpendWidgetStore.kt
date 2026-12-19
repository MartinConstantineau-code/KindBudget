package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import java.text.NumberFormat
import java.util.Locale

data class SafeToSpendWidgetSnapshot(
    val safeToSpendFormatted: String,
    val subtitle: String
)

object SafeToSpendWidgetStore {
    private const val PREFS_NAME = "kindbudget_safe_to_spend_widget"
    private const val KEY_SAFE_AMOUNT = "safe_amount"
    private const val KEY_SUBTITLE = "subtitle"

    fun update(
        context: Context,
        safeToSpendToday: Double,
        remainingThisMonth: Double,
        daysLeftInMonth: Int
    ) {
        val formatter = NumberFormat.getCurrencyInstance(Locale.US)
        val formattedSafe = formatter.format(safeToSpendToday.coerceAtLeast(0.0))
        val remainingLabel = if (remainingThisMonth >= 0.0) {
            "${formatter.format(remainingThisMonth)} left"
        } else {
            "Fresh start anytime"
        }
        val dayWord = if (daysLeftInMonth == 1) "day" else "days"
        val subtitle = "$remainingLabel • $daysLeftInMonth $dayWord left"

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_SAFE_AMOUNT, formattedSafe)
            putString(KEY_SUBTITLE, subtitle)
        }

        SafeToSpendWidgetProvider.refreshAll(context)
    }

    fun read(context: Context): SafeToSpendWidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val amount = prefs.getString(KEY_SAFE_AMOUNT, "$0.00") ?: "$0.00"
        val subtitle = prefs.getString(KEY_SUBTITLE, "Open KindBudget to sync") ?: "Open KindBudget to sync"
        return SafeToSpendWidgetSnapshot(amount, subtitle)
    }

    fun requestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, SafeToSpendWidgetProvider::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }
}
