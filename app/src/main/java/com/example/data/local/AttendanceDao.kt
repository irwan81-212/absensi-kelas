package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    // Profile
    @Query("SELECT * FROM school_profile WHERE id = 1")
    fun observeProfile(): Flow<SchoolProfileEntity?>

    @Query("SELECT * FROM school_profile WHERE id = 1")
    suspend fun getProfileOnce(): SchoolProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: SchoolProfileEntity)

    @Query("UPDATE school_profile SET activeRombelId = :rombelId WHERE id = 1")
    suspend fun updateActiveRombelId(rombelId: String)

    @Query("UPDATE school_profile SET selectedYear = :year, selectedMonth = :month WHERE id = 1")
    suspend fun updateSelectedPeriod(year: Int, month: Int)

    // Rombels
    @Query("SELECT * FROM rombels ORDER BY sortOrder ASC, rowid ASC")
    fun observeRombels(): Flow<List<RombelEntity>>

    @Query("SELECT * FROM rombels ORDER BY sortOrder ASC, rowid ASC")
    suspend fun getRombelsOnce(): List<RombelEntity>

    @Query("SELECT COUNT(*) FROM rombels")
    suspend fun countRombels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRombel(rombel: RombelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRombels(rombels: List<RombelEntity>)

    @Query("DELETE FROM rombels WHERE id = :rombelId")
    suspend fun deleteRombelById(rombelId: String)

    // Students
    @Query("SELECT * FROM students ORDER BY sortOrder ASC, rowid ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY sortOrder ASC, rowid ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM students WHERE rombelId = :rombelId")
    suspend fun getMaxStudentSortOrder(rombelId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: String)

    @Query("DELETE FROM students WHERE rombelId = :rombelId")
    suspend fun deleteStudentsByRombel(rombelId: String)

    // Attendance
    @Query("SELECT * FROM attendance_records")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceOnce(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance_records WHERE year = :year AND month = :month AND day = :day AND studentId = :studentId LIMIT 1")
    suspend fun getAttendanceCell(year: Int, month: Int, day: Int, studentId: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceList(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE year = :year AND month = :month AND day = :day AND studentId = :studentId")
    suspend fun deleteAttendanceCell(year: Int, month: Int, day: Int, studentId: String)

    @Query("DELETE FROM attendance_records WHERE studentId = :studentId")
    suspend fun deleteAttendanceByStudent(studentId: String)

    @Query("DELETE FROM attendance_records WHERE studentId IN (SELECT id FROM students WHERE rombelId = :rombelId)")
    suspend fun deleteAttendanceByRombel(rombelId: String)

    // Holidays
    @Query("SELECT * FROM holiday_months")
    fun observeAllHolidays(): Flow<List<HolidayMonthEntity>>

    @Query("SELECT * FROM holiday_months")
    suspend fun getAllHolidaysOnce(): List<HolidayMonthEntity>

    @Query("SELECT * FROM holiday_months WHERE periodKey = :periodKey LIMIT 1")
    suspend fun getHolidayMonthOnce(periodKey: String): HolidayMonthEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHolidayMonth(holiday: HolidayMonthEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHolidayMonths(holidays: List<HolidayMonthEntity>)

    @Query("DELETE FROM holiday_months WHERE periodKey = :periodKey")
    suspend fun deleteHolidayMonth(periodKey: String)

    // Clear all for Restore
    @Query("DELETE FROM school_profile")
    suspend fun clearProfiles()

    @Query("DELETE FROM rombels")
    suspend fun clearRombels()

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("DELETE FROM attendance_records")
    suspend fun clearAttendance()

    @Query("DELETE FROM holiday_months")
    suspend fun clearHolidays()

    @Transaction
    suspend fun replaceAllData(
        profile: SchoolProfileEntity,
        rombels: List<RombelEntity>,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
        holidays: List<HolidayMonthEntity>
    ) {
        clearAttendance()
        clearStudents()
        clearRombels()
        clearHolidays()
        clearProfiles()

        upsertProfile(profile)
        upsertRombels(rombels)
        upsertStudents(students)
        upsertAttendanceList(attendance)
        upsertHolidayMonths(holidays)
    }

    @Transaction
    suspend fun deleteRombelCascade(rombelId: String) {
        deleteAttendanceByRombel(rombelId)
        deleteStudentsByRombel(rombelId)
        deleteRombelById(rombelId)
    }

    @Transaction
    suspend fun deleteStudentCascade(studentId: String) {
        deleteAttendanceByStudent(studentId)
        deleteStudentById(studentId)
    }

    @Transaction
    suspend fun clearRombelStudentsCascade(rombelId: String) {
        deleteAttendanceByRombel(rombelId)
        deleteStudentsByRombel(rombelId)
    }
}
