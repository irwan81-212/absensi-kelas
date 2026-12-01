package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayMonthEntity
import com.example.data.local.RombelEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.StudentEntity
import com.example.data.util.CalendarUtils
import com.example.data.util.ImportedStudentRow
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AttendanceRepository(private val dao: AttendanceDao) {

    val profileFlow: Flow<SchoolProfileEntity?> = dao.observeProfile()
    val rombelsFlow: Flow<List<RombelEntity>> = dao.observeRombels()
    val studentsFlow: Flow<List<StudentEntity>> = dao.observeAllStudents()
    val attendanceFlow: Flow<List<AttendanceEntity>> = dao.observeAllAttendance()
    val holidaysFlow: Flow<List<HolidayMonthEntity>> = dao.observeAllHolidays()

    suspend fun ensureSeeded() {
        val existingProfile = dao.getProfileOnce()
        val existingRombels = dao.getRombelsOnce()
        if (existingProfile == null && existingRombels.isEmpty()) {
            val defaultProfile = SchoolProfileEntity()
            val defaultRombel = RombelEntity(
                id = "r_default",
                nama = "Kelas V-A",
                peran = "Guru Kelas",
                guruNama = "Irwan Maulana, S.Sos.I",
                guruNip = "198111102025211162",
                sortOrder = 0
            )
            val initialStudents = listOf(
                StudentEntity("s1", "r_default", "2026001", "Aditya Pratama", "L", 0),
                StudentEntity("s2", "r_default", "2026002", "Aisyah Putri Rahmadani", "P", 1),
                StudentEntity("s3", "r_default", "2026003", "Bima Sakti Nugroho", "L", 2),
                StudentEntity("s4", "r_default", "2026004", "Citra Kirana Dewi", "P", 3),
                StudentEntity("s5", "r_default", "2026005", "Dimas Anggara Putra", "L", 4)
            )
            dao.upsertProfile(defaultProfile)
            dao.upsertRombel(defaultRombel)
            dao.upsertStudents(initialStudents)
        } else if (existingProfile == null) {
            val fallbackRombelId = existingRombels.firstOrNull()?.id ?: "r_default"
            dao.upsertProfile(SchoolProfileEntity(activeRombelId = fallbackRombelId))
        }
    }

    suspend fun setActiveRombel(rombelId: String) {
        dao.updateActiveRombelId(rombelId)
    }

    suspend fun setSelectedPeriod(year: Int, month: Int) {
        dao.updateSelectedPeriod(year, month)
    }

    suspend fun toggleAttendanceCell(year: Int, month: Int, day: Int, studentId: String) {
        val existing = dao.getAttendanceCell(year, month, day, studentId)?.status ?: ""
        val next = CalendarUtils.nextStatus(existing)
        if (next.isEmpty()) {
            dao.deleteAttendanceCell(year, month, day, studentId)
        } else {
            dao.upsertAttendance(AttendanceEntity(year, month, day, studentId, next))
        }
    }

    suspend fun setAttendanceStatus(year: Int, month: Int, day: Int, studentId: String, status: String) {
        if (status.isEmpty()) {
            dao.deleteAttendanceCell(year, month, day, studentId)
        } else {
            dao.upsertAttendance(AttendanceEntity(year, month, day, studentId, status))
        }
    }

    /** Returns true if marked present, false if cleared */
    suspend fun toggleColumnPresent(
        year: Int,
        month: Int,
        day: Int,
        students: List<StudentEntity>,
        currentDayStatuses: Map<String, String>
    ): Boolean {
        if (students.isEmpty()) return false
        val allPresent = students.all { currentDayStatuses[it.id] == "H" }
        if (allPresent) {
            students.forEach { dao.deleteAttendanceCell(year, month, day, it.id) }
            return false
        } else {
            val records = students.map { AttendanceEntity(year, month, day, it.id, "H") }
            dao.upsertAttendanceList(records)
            return true
        }
    }

    suspend fun saveHolidayMonth(periodKey: String, daysMap: Map<Int, Boolean>, note: String) {
        dao.upsertHolidayMonth(
            HolidayMonthEntity(
                periodKey = periodKey,
                note = note.trim(),
                daysJson = CalendarUtils.encodeHolidayDaysMap(daysMap)
            )
        )
    }

    suspend fun resetHolidayMonth(periodKey: String) {
        dao.deleteHolidayMonth(periodKey)
    }

    suspend fun addRombel(nama: String, peran: String, guruNama: String, guruNip: String): RombelEntity {
        val existing = dao.getRombelsOnce()
        val newId = "r_${System.currentTimeMillis()}"
        val rombel = RombelEntity(
            id = newId,
            nama = nama.trim(),
            peran = peran.trim(),
            guruNama = guruNama.trim(),
            guruNip = guruNip.trim(),
            sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        )
        dao.upsertRombel(rombel)
        dao.updateActiveRombelId(newId)
        return rombel
    }

    suspend fun deleteRombel(rombelId: String): Boolean {
        val all = dao.getRombelsOnce()
        if (all.size <= 1) return false
        dao.deleteRombelCascade(rombelId)
        val remaining = dao.getRombelsOnce()
        val profile = dao.getProfileOnce()
        if (profile != null && profile.activeRombelId == rombelId && remaining.isNotEmpty()) {
            dao.updateActiveRombelId(remaining.first().id)
        }
        return true
    }

    suspend fun addStudent(rombelId: String, nis: String, nama: String, jk: String) {
        val maxSort = dao.getMaxStudentSortOrder(rombelId)
        val student = StudentEntity(
            id = "s_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            rombelId = rombelId,
            nis = nis.trim(),
            nama = nama.trim(),
            jk = if (jk.uppercase().startsWith("P")) "P" else "L",
            sortOrder = maxSort + 1
        )
        dao.upsertStudents(listOf(student))
    }

    suspend fun importStudents(rombelId: String, rows: List<ImportedStudentRow>): Int {
        if (rows.isEmpty()) return 0
        var nextSort = dao.getMaxStudentSortOrder(rombelId) + 1
        val stamp = System.currentTimeMillis()
        val entities = rows.mapIndexed { idx, row ->
            StudentEntity(
                id = "imp_${stamp}_$idx",
                rombelId = rombelId,
                nis = row.nis.trim(),
                nama = row.nama.trim(),
                jk = row.jk,
                sortOrder = nextSort++
            )
        }
        dao.upsertStudents(entities)
        return entities.size
    }

    suspend fun deleteStudent(studentId: String) {
        dao.deleteStudentCascade(studentId)
    }

    suspend fun clearStudentsInRombel(rombelId: String) {
        dao.clearRombelStudentsCascade(rombelId)
    }

    suspend fun saveProfile(
        sekolah: String,
        kelas: String,
        tahunAjaran: String,
        kota: String,
        kepsekNama: String,
        kepsekNip: String,
        guruNama: String,
        guruNip: String
    ) {
        val current = dao.getProfileOnce() ?: SchoolProfileEntity()
        val cleanSekolah = sekolah.trim().ifBlank { "SDN Klender 03 Pg." }
        val cleanKelas = kelas.trim().ifBlank { "Kelas V-A" }
        val cleanKota = kota.trim().ifBlank { "Jakarta" }

        dao.upsertProfile(
            current.copy(
                sekolah = cleanSekolah,
                kelas = cleanKelas,
                tahunAjaran = tahunAjaran,
                kota = cleanKota,
                kepsekNama = kepsekNama.trim(),
                kepsekNip = kepsekNip.trim(),
                guruNama = guruNama.trim(),
                guruNip = guruNip.trim()
            )
        )

        // Sync default rombel if present (matching HTML behavior)
        val rombels = dao.getRombelsOnce()
        val defRombel = rombels.find { it.id == "r_default" }
        if (defRombel != null) {
            dao.upsertRombel(
                defRombel.copy(
                    nama = cleanKelas,
                    guruNama = guruNama.trim().ifBlank { defRombel.guruNama },
                    guruNip = guruNip.trim().ifBlank { defRombel.guruNip }
                )
            )
        }
    }

    suspend fun exportBackupJson(): String {
        val profile = dao.getProfileOnce() ?: SchoolProfileEntity()
        val rombels = dao.getRombelsOnce()
        val students = dao.getAllStudentsOnce()
        val attendance = dao.getAllAttendanceOnce()
        val holidays = dao.getAllHolidaysOnce()

        val profileObj = JSONObject().apply {
            put("sekolah", profile.sekolah)
            put("kelas", profile.kelas)
            put("tahunAjaran", profile.tahunAjaran)
            put("kota", profile.kota)
            put("kepsekNama", profile.kepsekNama)
            put("kepsekNip", profile.kepsekNip)
            put("guruNama", profile.guruNama)
            put("guruNip", profile.guruNip)
        }

        val rombelsArr = JSONArray()
        rombels.forEach { r ->
            rombelsArr.put(JSONObject().apply {
                put("id", r.id)
                put("nama", r.nama)
                put("peran", r.peran)
                put("guruNama", r.guruNama)
                put("guruNip", r.guruNip)
            })
        }

        val studentsArr = JSONArray()
        students.forEach { s ->
            studentsArr.put(JSONObject().apply {
                put("id", s.id)
                put("rombelId", s.rombelId)
                put("nis", s.nis)
                put("nama", s.nama)
                put("jk", s.jk)
            })
        }

        val attendanceObj = JSONObject()
        attendance.groupBy { "${it.year}-${it.month}" }.forEach { (periodKey, listInPeriod) ->
            val periodObj = JSONObject()
            listInPeriod.groupBy { it.studentId }.forEach { (studentId, records) ->
                val stuObj = JSONObject()
                records.forEach { rec -> stuObj.put(rec.day.toString(), rec.status) }
                periodObj.put(studentId, stuObj)
            }
            attendanceObj.put(periodKey, periodObj)
        }

        val holidaysObj = JSONObject()
        holidays.forEach { h ->
            val hObj = JSONObject()
            val daysObj = try {
                JSONObject(h.daysJson.ifBlank { "{}" })
            } catch (_: Exception) {
                JSONObject()
            }
            hObj.put("days", daysObj)
            hObj.put("note", h.note)
            holidaysObj.put(h.periodKey, hObj)
        }

        val dataObj = JSONObject().apply {
            put("profile", profileObj)
            put("rombels", rombelsArr)
            put("activeRombelId", profile.activeRombelId)
            put("students", studentsArr)
            put("attendance", attendanceObj)
            put("customHolidays", holidaysObj)
            put("selectedYear", profile.selectedYear)
            put("selectedMonth", profile.selectedMonth)
        }

        val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val payload = JSONObject().apply {
            put("appName", "Sistem Absensi Siswa Digital")
            put("version", "1.0")
            put("exportedAt", isoNow)
            put("data", dataObj)
        }
        return payload.toString(2)
    }

    suspend fun restoreBackupJson(jsonText: String): Boolean {
        return try {
            val root = JSONObject(jsonText)
            val data = if (root.has("data")) root.getJSONObject("data") else root
            if (!data.has("profile") || !data.has("students")) return false

            val pObj = data.getJSONObject("profile")
            val rombelsArr = data.optJSONArray("rombels")
            val rombels = mutableListOf<RombelEntity>()
            if (rombelsArr != null && rombelsArr.length() > 0) {
                for (i in 0 until rombelsArr.length()) {
                    val r = rombelsArr.getJSONObject(i)
                    rombels.add(
                        RombelEntity(
                            id = r.optString("id", "r_$i"),
                            nama = r.optString("nama", "Kelas V-A"),
                            peran = r.optString("peran", "Guru Kelas"),
                            guruNama = r.optString("guruNama", ""),
                            guruNip = r.optString("guruNip", ""),
                            sortOrder = i
                        )
                    )
                }
            } else {
                rombels.add(
                    RombelEntity(
                        id = "r_default",
                        nama = pObj.optString("kelas", "Kelas V-A"),
                        peran = "Guru Kelas",
                        guruNama = pObj.optString("guruNama", ""),
                        guruNip = pObj.optString("guruNip", ""),
                        sortOrder = 0
                    )
                )
            }

            val activeRombelId = data.optString("activeRombelId", rombels.first().id)
                .takeIf { id -> rombels.any { it.id == id } } ?: rombels.first().id

            val profile = SchoolProfileEntity(
                id = 1,
                sekolah = pObj.optString("sekolah", "SDN Klender 03 Pg."),
                kelas = pObj.optString("kelas", "Kelas V-A"),
                tahunAjaran = pObj.optString("tahunAjaran", "2026/2027"),
                kota = pObj.optString("kota", "Jakarta"),
                kepsekNama = pObj.optString("kepsekNama", ""),
                kepsekNip = pObj.optString("kepsekNip", ""),
                guruNama = pObj.optString("guruNama", ""),
                guruNip = pObj.optString("guruNip", ""),
                activeRombelId = activeRombelId,
                selectedYear = data.optInt("selectedYear", 2026),
                selectedMonth = data.optInt("selectedMonth", 0).coerceIn(0, 11)
            )

            val studentsArr = data.getJSONArray("students")
            val students = mutableListOf<StudentEntity>()
            for (i in 0 until studentsArr.length()) {
                val s = studentsArr.getJSONObject(i)
                val nama = s.optString("nama", "").trim()
                if (nama.isNotEmpty()) {
                    students.add(
                        StudentEntity(
                            id = s.optString("id", "s_$i"),
                            rombelId = s.optString("rombelId", "r_default").ifBlank { "r_default" },
                            nis = s.optString("nis", ""),
                            nama = nama,
                            jk = if (s.optString("jk", "L").uppercase().startsWith("P")) "P" else "L",
                            sortOrder = i
                        )
                    )
                }
            }

            val attendanceList = mutableListOf<AttendanceEntity>()
            val attObj = data.optJSONObject("attendance")
            if (attObj != null) {
                val periodKeys = attObj.keys()
                while (periodKeys.hasNext()) {
                    val periodKey = periodKeys.next()
                    val parts = periodKey.split("-")
                    val y = parts.getOrNull(0)?.toIntOrNull() ?: continue
                    val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
                    val periodVal = attObj.optJSONObject(periodKey) ?: continue
                    val stuKeys = periodVal.keys()
                    while (stuKeys.hasNext()) {
                        val stuId = stuKeys.next()
                        val stuVal = periodVal.optJSONObject(stuId) ?: continue
                        val dayKeys = stuVal.keys()
                        while (dayKeys.hasNext()) {
                            val dayStr = dayKeys.next()
                            val dayInt = dayStr.toIntOrNull() ?: continue
                            val status = stuVal.optString(dayStr, "")
                            if (status in listOf("H", "S", "I", "A")) {
                                attendanceList.add(AttendanceEntity(y, m, dayInt, stuId, status))
                            }
                        }
                    }
                }
            }

            val holidayList = mutableListOf<HolidayMonthEntity>()
            val holObj = data.optJSONObject("customHolidays")
            if (holObj != null) {
                val keys = holObj.keys()
                while (keys.hasNext()) {
                    val periodKey = keys.next()
                    val cfg = holObj.optJSONObject(periodKey) ?: continue
                    val daysObj = cfg.optJSONObject("days") ?: JSONObject()
                    val note = cfg.optString("note", "")
                    holidayList.add(
                        HolidayMonthEntity(
                            periodKey = periodKey,
                            note = note,
                            daysJson = daysObj.toString()
                        )
                    )
                }
            }

            dao.replaceAllData(profile, rombels, students, attendanceList, holidayList)
            true
        } catch (_: Exception) {
            false
        }
    }
}
