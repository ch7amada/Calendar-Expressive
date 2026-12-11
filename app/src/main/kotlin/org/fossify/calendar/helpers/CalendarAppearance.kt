package org.fossify.calendar.helpers

enum class CalendarThemeMode {
    System,
    Dark,
    Light,
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Dark -> true
        Light -> false
    }
}

enum class CalendarPalette {
    System,
    Indigo,
    Teal,
    Violet,
    Plum,
}

data class CalendarAppearance(
    val mode: CalendarThemeMode = CalendarThemeMode.System,
    val palette: CalendarPalette = CalendarPalette.System,
)
