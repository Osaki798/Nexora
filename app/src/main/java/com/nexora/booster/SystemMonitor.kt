package com.nexora.booster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import kotlin.math.roundToInt

data class SystemData(
    val ramPercent: Int = 0,
    val freeRam: Double = 0.0,
    val totalRam: Double = 0.0,
    val temperature: Float? = null,
    val charge: Int? = null,
    val hz: Int = 0,
    val powerSave: Boolean = false,
    val thermal: Int = 0,
    val lowMemory: Boolean = false
)

object SystemMonitor {

    @Suppress("DEPRECATION")
    fun read(activity: Activity): SystemData {

        val memory = ActivityManager.MemoryInfo()

        val manager = activity.getSystemService(
            Context.ACTIVITY_SERVICE
        ) as ActivityManager

        manager.getMemoryInfo(memory)

        val power = activity.getSystemService(
            Context.POWER_SERVICE
        ) as PowerManager

        val battery = activity.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val temp = battery?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE,
            Int.MIN_VALUE
        )

        val level = battery?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, -1
        ) ?: -1

        val scale = battery?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val gb = 1073741824.0

        val percent = if (memory.totalMem > 0) {
            (
                100.0 *
                (memory.totalMem - memory.availMem) /
                memory.totalMem
            ).roundToInt()
        } else 0

        return SystemData(
            ramPercent = percent.coerceIn(0, 100),
            freeRam = memory.availMem / gb,
            totalRam = memory.totalMem / gb,

            temperature = if (
                temp != null && temp != Int.MIN_VALUE
            ) temp / 10f else null,

            charge = if (level >= 0 && scale > 0)
                level * 100 / scale else null,

            hz = activity.windowManager.defaultDisplay
                .refreshRate.roundToInt(),

            powerSave = power.isPowerSaveMode,
            thermal = power.currentThermalStatus,
            lowMemory = memory.lowMemory
        )
    }

    fun thermalText(status: Int): String {
        return when (status) {
            0 -> "Без ограничений"
            1 -> "Небольшой нагрев"
            2 -> "Умеренный нагрев"
            3 -> "Сильный нагрев"
            4 -> "Критический нагрев"
            5 -> "Аварийный режим"
            6 -> "Перегрев"
            else -> "Нет данных"
        }
    }
}
