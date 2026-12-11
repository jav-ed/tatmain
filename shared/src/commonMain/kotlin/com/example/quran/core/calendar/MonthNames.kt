package com.example.quran.core.calendar

/**
 * The Arabic names of the twelve Hijri months, set beside the English ones on the month page. They are our own labels for months, not Quran text (the same way the prayer names are),
 * and the owner may take them out (Project_Manag/Live_Working/Owner_Checks/to_Decide.md).
 */
object MonthNames {
    private val ARABIC = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun arabic(month: Int): String {
        require(month in 1..ARABIC.size) { "Hijri month $month does not exist: a month is 1 to 12" }
        return ARABIC[month - 1]
    }
}
