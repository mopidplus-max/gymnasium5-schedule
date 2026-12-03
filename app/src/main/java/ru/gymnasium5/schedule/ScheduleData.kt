package ru.gymnasium5.schedule

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Lesson(
    val num: Int,
    val subject: String,
    val room: String,
    val start: String,
    val end: String
)

object Days {
    val short = arrayOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")
    val full = arrayOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")
    val genitive = arrayOf("понедельник", "вторник", "среду", "четверг", "пятницу")
    val months = arrayOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
}

object Bells {
    val monday = listOf(
        "8:00" to "8:35", "8:55" to "9:40", "10:00" to "10:45", "11:05" to "11:50",
        "12:05" to "12:50", "13:00" to "13:45", "13:55" to "14:40"
    )

    val tueFri = listOf(
        "8:00" to "8:45", "9:05" to "9:50", "10:10" to "10:55", "11:15" to "12:00",
        "12:15" to "13:00", "13:10" to "13:55", "14:05" to "14:50"
    )

    fun forDay(day: Int) = if (day == 0) monday else tueFri

    fun breakAfter(day: Int, num: Int): Int? = when (num) {
        1, 2, 3 -> 20
        4 -> 15
        5, 6 -> 10
        else -> null
    }
}

object DefaultSchedule {

    private fun lesson(day: Int, num: Int, subject: String, room: String): Lesson {
        val bell = Bells.forDay(day).getOrNull(num - 1) ?: ("" to "")
        return Lesson(num, subject, room, bell.first, bell.second)
    }

    fun build(): MutableMap<Int, MutableList<Lesson>> {
        val map = LinkedHashMap<Int, MutableList<Lesson>>()
        map[0] = mutableListOf(
            lesson(0, 1, "Разговор о важном", ""),
            lesson(0, 2, "Биология", ""),
            lesson(0, 3, "История", "36"),
            lesson(0, 4, "Русский язык", "24"),
            lesson(0, 5, "Математика", "8"),
            lesson(0, 6, "Английский язык/Информатика", "38/41")
        )
        map[1] = mutableListOf(
            lesson(1, 1, "Русский язык", "24"),
            lesson(1, 2, "Литература", "24"),
            lesson(1, 3, "География", "40"),
            lesson(1, 4, "Математика", "8"),
            lesson(1, 5, "История", "36"),
            lesson(1, 6, "Физкультура", "с/з")
        )
        map[2] = mutableListOf(
            lesson(2, 1, "Русский язык", "24"),
            lesson(2, 2, "Математика", "8"),
            lesson(2, 3, "Английский язык/Информатика", "38/41"),
            lesson(2, 4, "История", "36"),
            lesson(2, 5, "Русский язык", "24"),
            lesson(2, 6, "Технология", "35/10"),
            lesson(2, 7, "Физкультура", "с/з")
        )
        map[3] = mutableListOf(
            lesson(3, 1, "Русский язык", "22"),
            lesson(3, 2, "Литература", "22"),
            lesson(3, 3, "Математика", "8"),
            lesson(3, 4, "Музыка", "9"),
            lesson(3, 5, "Английский язык", "38/39"),
            lesson(3, 6, "ИЗО", "9"),
            lesson(3, 7, "Россия — мои горизонты", "")
        )
        map[4] = mutableListOf(
            lesson(4, 1, "Русский язык", "24"),
            lesson(4, 2, "Экономика", "36"),
            lesson(4, 3, "Технология", "35/11"),
            lesson(4, 4, "Английский язык", "38/39"),
            lesson(4, 5, "Математика", "8"),
            lesson(4, 6, "Литература", "24")
        )
        return map
    }
}

class ScheduleStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("schedule_v1", Context.MODE_PRIVATE)

    var schedule: MutableMap<Int, MutableList<Lesson>> = load()
        private set

    val themeId: String
        get() = prefs.getString(KEY_THEME, "glass") ?: "glass"

    val accent: Int?
        get() = prefs.getInt(KEY_ACCENT, 0).takeIf { it != 0 }

    fun setTheme(id: String) {
        prefs.edit().putString(KEY_THEME, id).apply()
    }

    fun setAccent(color: Int?) {
        prefs.edit().putInt(KEY_ACCENT, color ?: 0).apply()
    }

    fun upsert(day: Int, lesson: Lesson, oldNum: Int? = null) {
        val list = schedule.getOrPut(day) { mutableListOf() }
        if (oldNum != null) list.removeAll { it.num == oldNum }
        list.removeAll { it.num == lesson.num }
        list.add(lesson)
        list.sortBy { it.num }
        persist()
    }

    fun delete(day: Int, num: Int) {
        schedule[day]?.removeAll { it.num == num }
        persist()
    }

    fun lessons(day: Int): List<Lesson> =
        schedule[day].orEmpty().sortedBy { it.num }

    fun reload() {
        schedule = load()
    }

    private fun persist(map: Map<Int, List<Lesson>> = schedule) {
        val root = JSONArray()
        for (day in 0..4) {
            val dayArray = JSONArray()
            for (l in map[day].orEmpty().sortedBy { it.num }) {
                dayArray.put(
                    JSONObject()
                        .put("num", l.num)
                        .put("subject", l.subject)
                        .put("room", l.room)
                        .put("start", l.start)
                        .put("end", l.end)
                )
            }
            root.put(dayArray)
        }
        prefs.edit().putString(KEY_SCHEDULE, root.toString()).apply()
    }

    private fun load(): MutableMap<Int, MutableList<Lesson>> {
        val raw = prefs.getString(KEY_SCHEDULE, null)
        if (raw == null) {
            val defaults = DefaultSchedule.build()
            persist(defaults)
            markDataVersion()
            return defaults
        }
        val map = try {
            val root = JSONArray(raw)
            val parsed = LinkedHashMap<Int, MutableList<Lesson>>()
            for (day in 0..4) {
                val list = mutableListOf<Lesson>()
                val dayArray = root.optJSONArray(day)
                if (dayArray != null) {
                    for (i in 0 until dayArray.length()) {
                        val o = dayArray.optJSONObject(i) ?: continue
                        list.add(
                            Lesson(
                                num = o.optInt("num", i + 1),
                                subject = o.optString("subject", ""),
                                room = o.optString("room", ""),
                                start = o.optString("start", ""),
                                end = o.optString("end", "")
                            )
                        )
                    }
                }
                parsed[day] = list.sortedBy { it.num }.toMutableList()
            }
            parsed
        } catch (e: Exception) {
            val defaults = DefaultSchedule.build()
            persist(defaults)
            defaults
        }
        return migrate(map)
    }

    /**
     * Обновляет расписание по умолчанию, не трогая ручные правки:
     * понедельник меняется, только если он всё ещё совпадает со старой версией.
     */
    private fun migrate(map: MutableMap<Int, MutableList<Lesson>>): MutableMap<Int, MutableList<Lesson>> {
        if (prefs.getInt(KEY_DATA_VERSION, 1) >= DATA_VERSION) return map
        val monday = map[0].orEmpty()
        val isOldMonday = monday.size == 5 &&
            monday[1].subject == "История" &&
            monday[2].subject == "Русский язык"
        if (isOldMonday) {
            map[0] = DefaultSchedule.build()[0]!!
            persist(map)
        }
        markDataVersion()
        return map
    }

    private fun markDataVersion() {
        prefs.edit().putInt(KEY_DATA_VERSION, DATA_VERSION).apply()
    }

    companion object {
        private const val KEY_SCHEDULE = "schedule"
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_DATA_VERSION = "data_version"
        private const val DATA_VERSION = 2
    }
}

fun parseTime(value: String): Int? {
    val m = Regex("(\\d{1,2})[:.](\\d{2})").find(value.trim()) ?: return null
    val h = m.groupValues[1].toIntOrNull() ?: return null
    val min = m.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || min !in 0..59) return null
    return h * 60 + min
}

fun formatMinutes(total: Int): String = "${total / 60}:${(total % 60).toString().padStart(2, '0')}"

fun Lesson.startMinutes(): Int? = parseTime(start)
fun Lesson.endMinutes(): Int? = parseTime(end)

fun Calendar.dayIndex(): Int = when (get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> 0
    Calendar.TUESDAY -> 1
    Calendar.WEDNESDAY -> 2
    Calendar.THURSDAY -> 3
    Calendar.FRIDAY -> 4
    else -> -1
}

fun Calendar.minutesOfDay(): Int =
    get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)

fun dateLabel(cal: Calendar): String =
    "${cal.get(Calendar.DAY_OF_MONTH)} ${Days.months[cal.get(Calendar.MONTH)]}"

fun mondayOfWeek(): Calendar {
    val cal = Calendar.getInstance()
    val diff = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> -1
        Calendar.WEDNESDAY -> -2
        Calendar.THURSDAY -> -3
        Calendar.FRIDAY -> -4
        else -> 2
    }
    cal.add(Calendar.DAY_OF_MONTH, diff)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal
}

fun nextMonday(): Calendar {
    val cal = Calendar.getInstance()
    val diff = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 7
        Calendar.SUNDAY -> 1
        else -> 8 - cal.get(Calendar.DAY_OF_WEEK)
    }
    cal.add(Calendar.DAY_OF_MONTH, diff)
    return cal
}

fun gapLabel(minutes: Int): String {
    if (minutes <= 0) return "сейчас"
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "через $m мин"
        m == 0 -> "через $h ч"
        else -> "через $h ч $m мин"
    }
}
