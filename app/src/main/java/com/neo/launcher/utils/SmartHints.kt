package com.neo.launcher.utils

/** One short, useful line for the home screen, built from battery, weather and focus state. */
object SmartHints {
    private const val WEATHER_FRESH_MS = 3L * 60L * 60L * 1000L

    fun compute(prefs: Prefs, batteryPercent: Int, charging: Boolean): String? {
        if (Focus.isActive(prefs)) {
            return if (prefs.focusMode == 2) {
                "FOCUS ON UNTIL " + Focus.formatMinutes(prefs.focusEndMin)
            } else {
                "FOCUS MODE ON"
            }
        }
        if (!prefs.smartHints) return null
        if (batteryPercent in 0..15 && !charging) return "LOW BATTERY: SAVE POWER"
        if (prefs.weatherEnabled) {
            val w = prefs.getWeather()
            val city = prefs.weatherCity.trim()
            if (w != null && w.city.equals(city, ignoreCase = true) &&
                System.currentTimeMillis() - w.timeMs < WEATHER_FRESH_MS
            ) {
                if (w.code in 51..67 || w.code in 80..82 || w.code in 95..99) return "BRING AN UMBRELLA"
                if (w.tempC >= 38) return "STAY HYDRATED"
                if (w.tempC <= 10) return "WEAR A JACKET"
            }
        }
        return null
    }
}
