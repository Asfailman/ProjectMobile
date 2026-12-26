package com.example.projectmobile.network

import java.util.Locale
import kotlin.math.roundToInt

object WeatherHelper {

    fun conditionLabel(code: Int): String {
        return when (code) {
            0 -> "Clear sky"
            1, 2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55, 56, 57 -> "Light drizzle"
            61, 63, 65, 66, 67 -> "Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Rain showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Variable conditions"
        }
    }

    fun isRainyOrStorm(code: Int): Boolean {
        return code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
    }

    fun customerAdvisory(code: Int): String {
        return when {
            code in listOf(95, 96, 99) -> "Thunderstorm nearby. Delivery riders may take longer."
            isRainyOrStorm(code) -> "Rain in the area. Allow extra time for delivery orders."
            else -> "Weather looks clear for takeaway and delivery."
        }
    }

    fun adminAdvisory(code: Int): String {
        return when {
            code in listOf(95, 96, 99) -> "Storm alert. Expect delivery delays and higher rider wait times."
            isRainyOrStorm(code) -> "Rainy weather. Prepare for a possible increase in delivery orders."
            else -> "Good conditions for normal kitchen and delivery pacing."
        }
    }

    fun formatTemperature(tempC: Double): String {
        val rounded = if (tempC.isNaN()) 0 else tempC.roundToInt()
        return "$rounded°C"
    }

    fun formatWind(windKmh: Double): String {
        val safe = if (windKmh.isNaN() || windKmh < 0.0) 0.0 else windKmh
        return String.format(Locale.US, "%.0f km/h wind", safe)
    }
}
