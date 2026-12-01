package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "school_profile")
data class SchoolProfileEntity(
    @PrimaryKey val id: Int = 1,
    val sekolah: String = "SDN Klender 03 Pg.",
    val kelas: String = "Kelas V-A",
    val tahunAjaran: String = "2026/2027",
    val kota: String = "Jakarta",
    val kepsekNama: String = "Ovi Oktavia, M.Pd",
    val kepsekNip: String = "198810142011012009",
    val guruNama: String = "Irwan Maulana, S.Sos.I",
    val guruNip: String = "198111102025211162",
    val activeRombelId: String = "r_default",
    val selectedYear: Int = 2026,
    val selectedMonth: Int = 0
)

@Entity(tableName = "rombels")
data class RombelEntity(
    @PrimaryKey val id: String,
    val nama: String,
    val peran: String,
    val guruNama: String,
    val guruNip: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val rombelId: String,
    val nis: String,
    val nama: String,
    val jk: String, // "L" or "P"
    val sortOrder: Int = 0
)

@Entity(
    tableName = "attendance_records",
    primaryKeys = ["year", "month", "day", "studentId"]
)
data class AttendanceEntity(
    val year: Int,
    val month: Int,
    val day: Int,
    val studentId: String,
    val status: String // "H", "S", "I", "A"
)

@Entity(tableName = "holiday_months")
data class HolidayMonthEntity(
    @PrimaryKey val periodKey: String, // e.g., "2026-0"
    val note: String = "",
    val daysJson: String = "{}" // JSON object of day -> boolean
)
