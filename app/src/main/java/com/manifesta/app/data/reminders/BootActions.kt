package com.manifesta.app.data.reminders

/** Siaran sistem yang membuat jadwal alarm perlu dipasang ulang. */
object BootActions {
    const val BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"
    const val QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    const val PACKAGE_REPLACED = "android.intent.action.MY_PACKAGE_REPLACED"
    const val TIMEZONE_CHANGED = "android.intent.action.TIMEZONE_CHANGED"
    const val TIME_SET = "android.intent.action.TIME_SET"

    private val reschedule = setOf(
        BOOT_COMPLETED, QUICKBOOT_POWERON, PACKAGE_REPLACED, TIMEZONE_CHANGED, TIME_SET
    )

    fun shouldReschedule(action: String?): Boolean = action in reschedule

    /** Zona waktu atau jam berubah: waktu picu tersimpan harus dihitung ulang. */
    fun needsRecompute(action: String?): Boolean = action == TIMEZONE_CHANGED || action == TIME_SET
}
