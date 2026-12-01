package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayMonthEntity
import com.example.data.local.RombelEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.StudentEntity
import com.example.data.util.CalendarUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SchoolProfileFs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sekolah: String = "SDN Klender 03 Pg.",
    val kelas: String = "Kelas V-A",
    val tahunAjaran: String = "2026/2027",
    val kota: String = "Jakarta",
    val kepsekNama: String = "Ovi Oktavia, M.Pd",
    val kepsekNip: String = "198810142011012009",
    val guruNama: String = "Irwan Maulana, S.Sos.I",
    val guruNip: String = "198111102025211162",
    val activeRombelId: String = "r_default",
    val selectedYear: Long = 2026L,
    val selectedMonth: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): SchoolProfileEntity = SchoolProfileEntity(
        id = 1,
        sekolah = sekolah,
        kelas = kelas,
        tahunAjaran = tahunAjaran,
        kota = kota,
        kepsekNama = kepsekNama,
        kepsekNip = kepsekNip,
        guruNama = guruNama,
        guruNip = guruNip,
        activeRombelId = activeRombelId,
        selectedYear = selectedYear.toInt(),
        selectedMonth = selectedMonth.toInt().coerceIn(0, 11)
    )
}

@Keep
@IgnoreExtraProperties
data class RombelFs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nama: String = "",
    val peran: String = "",
    val guruNama: String = "",
    val guruNip: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): RombelEntity = RombelEntity(
        id = id,
        nama = nama,
        peran = peran,
        guruNama = guruNama,
        guruNip = guruNip,
        sortOrder = sortOrder.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class StudentFs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rombelId: String = "r_default",
    val nis: String = "",
    val nama: String = "",
    val jk: String = "L",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): StudentEntity = StudentEntity(
        id = id,
        rombelId = rombelId,
        nis = nis,
        nama = nama,
        jk = if (jk.uppercase().startsWith("P")) "P" else "L",
        sortOrder = sortOrder.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecordFs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val year: Long = 2026L,
    val month: Long = 0L,
    val day: Long = 1L,
    val studentId: String = "",
    val status: String = "H",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): AttendanceEntity = AttendanceEntity(
        year = year.toInt(),
        month = month.toInt().coerceIn(0, 11),
        day = day.toInt().coerceIn(1, 31),
        studentId = studentId,
        status = status
    )
}

@Keep
@IgnoreExtraProperties
data class HolidayMonthFs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodKey: String = "",
    val note: String = "",
    val days: Map<String, Boolean> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): HolidayMonthEntity {
        val intMap = days.mapNotNull { (k, v) ->
            k.toIntOrNull()?.let { it to v }
        }.toMap()
        return HolidayMonthEntity(
            periodKey = periodKey.ifBlank { id },
            note = note,
            daysJson = CalendarUtils.encodeHolidayDaysMap(intMap)
        )
    }
}
