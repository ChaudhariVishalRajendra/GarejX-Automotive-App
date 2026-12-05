package com.scet.garagex_application.ui.utils

import android.util.Patterns
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object FormValidators {
    private val INDIAN_PHONE_REGEX = Regex("^(\\+91|91|0)?[6-9]\\d{9}$")
    private val INDIAN_PLATE_REGEX = Regex("^([A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}|[0-9]{2}BH[0-9]{4}[A-Z]{1,2})$")

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun isValidIndianPhone(phone: String): Boolean {
        val cleaned = phone.replace(Regex("[\\s\\-()]"), "")
        return INDIAN_PHONE_REGEX.matches(cleaned)
    }

    fun isValidIndianPlate(plate: String): Boolean {
        val cleaned = plate.trim().uppercase().replace(Regex("[\\s\\-]"), "")
        return INDIAN_PLATE_REGEX.matches(cleaned)
    }

    fun isValidYear(yearText: String): Boolean {
        val year = yearText.trim().toIntOrNull() ?: return false
        val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
        return year in 1980..maxYear
    }

    fun filterDecimalInput(input: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for (c in input) {
            if (c.isDigit()) {
                sb.append(c)
            } else if (c == '.' && !hasDot) {
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                hasDot = true
            }
        }
        return sb.toString()
    }

    fun isValidServerUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        return try {
            val parsed = java.net.URL(trimmed)
            !parsed.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isTodayOrFuturePickerDate(utcMillis: Long): Boolean {
        val pickerSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val localTodaySdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val pickedDay = pickerSdf.format(Date(utcMillis))
        val todayDay = localTodaySdf.format(Date())
        return pickedDay >= todayDay
    }
}
