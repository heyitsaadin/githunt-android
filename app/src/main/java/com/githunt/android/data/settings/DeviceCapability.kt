package com.githunt.android.data.settings

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Works out whether this phone can comfortably run the iOS look (Glasmio's liquid glass). That look
 * blurs and refracts the page live, so it needs Android 12+ (RenderEffect / AGSL) and a phone with
 * enough memory and graphics headroom to do it smoothly. No permission is needed for any of this.
 *
 * Used only to pick the *default* Appearance on first run. Once the person picks a look themselves
 * in Settings > Appearance, that choice always wins.
 */
object DeviceCapability {
    // A "4 GB" phone reports a little under 4 GiB to apps, so this sits just under that.
    private const val MIN_RAM_BYTES = 3_300_000_000L

    fun supportsIosLook(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        if (am.isLowRamDevice) return false
        // Phones that declare a media performance class of Android 12 or newer are mid/high-end by
        // definition. Many devices leave it unset (0), so fall back to a plain memory check.
        if (Build.VERSION.MEDIA_PERFORMANCE_CLASS >= Build.VERSION_CODES.S) return true
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return info.totalMem >= MIN_RAM_BYTES
    }

    /** iOS when the phone can handle it, Android otherwise. */
    fun recommendedSkin(context: Context): AppearanceSkin =
        if (supportsIosLook(context)) AppearanceSkin.Ios else AppearanceSkin.Android
}
