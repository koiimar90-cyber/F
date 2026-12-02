package com.myschedule.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Резервная копия расписания в JSON: уроки + расписание звонков. */
object BackupManager {
    data class Backup(val lessons: List<Lesson>, val bells: List<BellSlot>)

    fun toJson(lessons: List<Lesson>, bells: List<BellSlot>): String {
        val ls = JSONArray()
        lessons.forEach {
            ls.put(
                JSONObject()
                    .put("day", it.dayOfWeek)
                    .put("subject", it.subject)
                    .put("room", it.room)
                    .put("start", it.startMinutes)
                    .put("end", it.endMinutes)
                    .put("color", it.color)
                    .put("icon", it.icon)
                    .put("note", it.note)
            )
        }
        val bs = JSONArray()
        bells.forEach {
            bs.put(JSONObject().put("number", it.number).put("start", it.startMinutes).put("end", it.endMinutes))
        }
        return JSONObject()
            .put("app", "MySchedule")
            .put("version", 1)
            .put("lessons", ls)
            .put("bells", bs)
            .toString(2)
    }

    fun parse(json: String): Backup {
        val root = JSONObject(json)
        require(root.optString("app") == "MySchedule") { "Это не копия My Schedule" }

        val lessons = mutableListOf<Lesson>()
        val la = root.optJSONArray("lessons") ?: JSONArray()
        for (i in 0 until la.length()) {
            val o = la.getJSONObject(i)
            val day = o.getInt("day")
            val s = o.getInt("start")
            val e = o.getInt("end")
            val subject = o.getString("subject").trim().take(60)
            if (day !in 1..6 || s !in 0..1439 || e !in 1..1440 || e <= s || subject.isEmpty()) continue
            lessons += Lesson(
                dayOfWeek = day,
                subject = subject,
                room = o.optString("room", "").take(20),
                startMinutes = s,
                endMinutes = e,
                color = o.optInt("color", SubjectColors.forSubject(subject)),
                icon = o.optString("icon", "").take(8),
                note = o.optString("note", "").take(120),
            )
        }

        val bells = mutableListOf<BellSlot>()
        val ba = root.optJSONArray("bells") ?: JSONArray()
        for (i in 0 until ba.length()) {
            val o = ba.getJSONObject(i)
            val n = o.getInt("number")
            val s = o.getInt("start")
            val e = o.getInt("end")
            if (n !in 1..20 || s !in 0..1439 || e !in 1..1440 || e <= s) continue
            bells += BellSlot(n, s, e)
        }
        return Backup(lessons, bells.distinctBy { it.number }.sortedBy { it.number })
    }
}
