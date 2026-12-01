package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayMonthEntity
import com.example.data.local.RombelEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.StudentEntity
import com.example.data.repository.AttendanceRepository
import com.example.data.util.AnnualRecapExportRow
import com.example.data.util.CalendarUtils
import com.example.data.util.PdfPrintHelper
import com.example.data.util.XlsxHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class MonthlyRecapSummary(
    val monthName: String,
    val sakitCount: Int,
    val sakitPercent: String,
    val izinCount: Int,
    val izinPercent: String,
    val alfaCount: Int,
    val alfaPercent: String,
    val totalAbsentCount: Int,
    val totalAbsentPercent: String,
    val effectiveDays: Int,
    val totalStudents: Int,
    val holidayNote: String
)

data class AnnualSummaryTotals(
    val hadir: Int = 0,
    val sakit: Int = 0,
    val izin: Int = 0,
    val alfa: Int = 0
)

data class AttendanceUiState(
    val isLoading: Boolean = true,
    val profile: SchoolProfileEntity = SchoolProfileEntity(),
    val rombels: List<RombelEntity> = emptyList(),
    val activeRombel: RombelEntity = RombelEntity("r_default", "Kelas V-A", "Guru Kelas", "Irwan Maulana, S.Sos.I", "198111102025211162"),
    val allStudents: List<StudentEntity> = emptyList(),
    val activeStudents: List<StudentEntity> = emptyList(),
    val selectedYear: Int = 2026,
    val selectedMonth: Int = 0,
    val rekapYear: Int = 2026,
    val monthAttendanceMap: Map<String, Map<Int, String>> = emptyMap(), // studentId -> (day -> status)
    val holidayDaysMap: Map<Int, Boolean> = emptyMap(),
    val holidayNote: String = "",
    val configuredHolidayMonthsCount: Int = 0,
    val monthlyRecap: MonthlyRecapSummary = MonthlyRecapSummary(
        monthName = "Januari",
        sakitCount = 0, sakitPercent = "0.00",
        izinCount = 0, izinPercent = "0.00",
        alfaCount = 0, alfaPercent = "0.00",
        totalAbsentCount = 0, totalAbsentPercent = "0.00",
        effectiveDays = 0, totalStudents = 0, holidayNote = ""
    ),
    val annualRows: List<AnnualRecapExportRow> = emptyList(),
    val annualTotals: AnnualSummaryTotals = AnnualSummaryTotals()
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AttendanceRepository(AppDatabase.getInstance(application).attendanceDao())

    private val _rekapYear = MutableStateFlow(2026)
    private val _rekapYearInitialized = MutableStateFlow(false)

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<AttendanceUiState> = combine(
        repository.profileFlow,
        repository.rombelsFlow,
        repository.studentsFlow,
        repository.attendanceFlow,
        repository.holidaysFlow,
        _rekapYear
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profile = values[0] as? SchoolProfileEntity ?: SchoolProfileEntity()
        @Suppress("UNCHECKED_CAST")
        val rombels = values[1] as List<RombelEntity>
        @Suppress("UNCHECKED_CAST")
        val allStudents = values[2] as List<StudentEntity>
        @Suppress("UNCHECKED_CAST")
        val allAttendance = values[3] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val allHolidays = values[4] as List<HolidayMonthEntity>
        val currentRekapYear = values[5] as Int

        val effectiveRekapYear = if (!_rekapYearInitialized.value) {
            profile.selectedYear
        } else {
            currentRekapYear
        }

        val activeRombel = rombels.find { it.id == profile.activeRombelId }
            ?: rombels.firstOrNull()
            ?: RombelEntity(
                id = "r_default",
                nama = profile.kelas,
                peran = "Guru Kelas",
                guruNama = profile.guruNama,
                guruNip = profile.guruNip
            )

        val activeStudents = allStudents.filter { it.rombelId == activeRombel.id }
        val year = profile.selectedYear
        val month = profile.selectedMonth.coerceIn(0, 11)
        val periodKey = "$year-$month"

        val holidayEntity = allHolidays.find { it.periodKey == periodKey }
        val holidayDaysMap = holidayEntity?.let { CalendarUtils.parseHolidayDaysMap(it.daysJson) } ?: emptyMap()
        val holidayNote = holidayEntity?.note.orEmpty()

        val monthAttendanceMap = mutableMapOf<String, MutableMap<Int, String>>()
        allAttendance.forEach { rec ->
            if (rec.year == year && rec.month == month) {
                monthAttendanceMap.getOrPut(rec.studentId) { mutableMapOf() }[rec.day] = rec.status
            }
        }

        // Compute monthly recap
        val daysCount = CalendarUtils.getDaysInMonth(year, month)
        val effectiveDays = CalendarUtils.getEffectiveDaysCount(year, month, holidayDaysMap)
        var monthS = 0
        var monthI = 0
        var monthA = 0
        activeStudents.forEach { student ->
            val stuMap = monthAttendanceMap[student.id].orEmpty()
            for (d in 1..daysCount) {
                if (!CalendarUtils.isDayHoliday(year, month, d, holidayDaysMap)) {
                    when (stuMap[d]) {
                        "S" -> monthS++
                        "I" -> monthI++
                        "A" -> monthA++
                    }
                }
            }
        }
        val denom = activeStudents.size * effectiveDays
        val totalAbsent = monthS + monthI + monthA
        val monthlyRecap = MonthlyRecapSummary(
            monthName = CalendarUtils.NAMA_BULAN.getOrElse(month) { "Januari" },
            sakitCount = monthS,
            sakitPercent = if (denom > 0) CalendarUtils.formatPercent((monthS.toDouble() / denom) * 100.0) else "0.00",
            izinCount = monthI,
            izinPercent = if (denom > 0) CalendarUtils.formatPercent((monthI.toDouble() / denom) * 100.0) else "0.00",
            alfaCount = monthA,
            alfaPercent = if (denom > 0) CalendarUtils.formatPercent((monthA.toDouble() / denom) * 100.0) else "0.00",
            totalAbsentCount = totalAbsent,
            totalAbsentPercent = if (denom > 0) CalendarUtils.formatPercent((totalAbsent.toDouble() / denom) * 100.0) else "0.00",
            effectiveDays = effectiveDays,
            totalStudents = activeStudents.size,
            holidayNote = holidayNote
        )

        // Compute annual recap for effectiveRekapYear
        val attByStudentInRekapYear = allAttendance
            .filter { it.year == effectiveRekapYear }
            .groupBy { it.studentId }

        var grandH = 0
        var grandS = 0
        var grandI = 0
        var grandA = 0
        val annualRows = activeStudents.mapIndexed { idx, student ->
            val records = attByStudentInRekapYear[student.id].orEmpty()
            var h = 0
            var s = 0
            var i = 0
            var a = 0
            records.forEach { rec ->
                when (rec.status) {
                    "H" -> h++
                    "S" -> s++
                    "I" -> i++
                    "A" -> a++
                }
            }
            grandH += h
            grandS += s
            grandI += i
            grandA += a
            val totalRecorded = h + s + i + a
            val pct = if (totalRecorded > 0) {
                "${CalendarUtils.formatPercentOneDecimal((h.toDouble() / totalRecorded) * 100.0)}%"
            } else {
                "0.0%"
            }
            AnnualRecapExportRow(
                no = idx + 1,
                nis = student.nis,
                nama = student.nama,
                jk = student.jk,
                hadir = h,
                sakit = s,
                izin = i,
                alfa = a,
                totalHari = totalRecorded,
                persentase = pct
            )
        }

        AttendanceUiState(
            isLoading = false,
            profile = profile,
            rombels = rombels,
            activeRombel = activeRombel,
            allStudents = allStudents,
            activeStudents = activeStudents,
            selectedYear = year,
            selectedMonth = month,
            rekapYear = effectiveRekapYear,
            monthAttendanceMap = monthAttendanceMap,
            holidayDaysMap = holidayDaysMap,
            holidayNote = holidayNote,
            configuredHolidayMonthsCount = allHolidays.size,
            monthlyRecap = monthlyRecap,
            annualRows = annualRows,
            annualTotals = AnnualSummaryTotals(grandH, grandS, grandI, grandA)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AttendanceUiState()
    )

    private fun emitToast(msg: String) {
        _toastMessages.tryEmit(msg)
    }

    fun selectRombel(rombelId: String) {
        viewModelScope.launch {
            repository.setActiveRombel(rombelId)
        }
    }

    fun selectPeriod(year: Int, month: Int) {
        viewModelScope.launch {
            repository.setSelectedPeriod(year, month)
        }
    }

    fun selectRekapYear(year: Int) {
        _rekapYearInitialized.value = true
        _rekapYear.value = year
    }

    fun toggleAttendanceCell(studentId: String, day: Int) {
        val state = uiState.value
        if (CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, day, state.holidayDaysMap)) return
        viewModelScope.launch {
            repository.toggleAttendanceCell(state.selectedYear, state.selectedMonth, day, studentId)
        }
    }

    fun setAttendanceStatus(studentId: String, day: Int, status: String) {
        val state = uiState.value
        if (CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, day, state.holidayDaysMap)) return
        viewModelScope.launch {
            repository.setAttendanceStatus(state.selectedYear, state.selectedMonth, day, studentId, status)
        }
    }

    fun fillColumnPresent(day: Int) {
        val state = uiState.value
        if (state.activeStudents.isEmpty()) return
        if (CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, day, state.holidayDaysMap)) {
            emitToast("Tanggal $day terkunci sebagai hari libur.")
            return
        }
        viewModelScope.launch {
            val currentDayStatuses = state.activeStudents.associate { s ->
                s.id to (state.monthAttendanceMap[s.id]?.get(day) ?: "")
            }
            val marked = repository.toggleColumnPresent(
                state.selectedYear,
                state.selectedMonth,
                day,
                state.activeStudents,
                currentDayStatuses
            )
            emitToast(
                if (marked) "Semua siswa ditandai Hadir (✓) pada tanggal $day."
                else "Absensi tanggal $day dikosongkan."
            )
        }
    }

    fun markAllPresentToday() {
        val state = uiState.value
        val now = Calendar.getInstance()
        val targetDay = if (
            now.get(Calendar.YEAR) == state.selectedYear &&
            now.get(Calendar.MONTH) == state.selectedMonth
        ) {
            now.get(Calendar.DAY_OF_MONTH)
        } else {
            1
        }
        if (CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, targetDay, state.holidayDaysMap)) {
            emitToast("Tanggal tersebut adalah hari libur sesuai kalender pendidikan.")
            return
        }
        fillColumnPresent(targetDay)
    }

    fun saveHolidayConfig(daysMap: Map<Int, Boolean>, note: String) {
        val state = uiState.value
        val periodKey = "${state.selectedYear}-${state.selectedMonth}"
        viewModelScope.launch {
            repository.saveHolidayMonth(periodKey, daysMap, note)
            emitToast("Pengaturan kalender pendidikan berhasil diterapkan!")
        }
    }

    fun resetMonthHolidays() {
        val state = uiState.value
        val periodKey = "${state.selectedYear}-${state.selectedMonth}"
        viewModelScope.launch {
            repository.resetHolidayMonth(periodKey)
            emitToast("Kalender bulan ini dikembalikan ke default (Sabtu & Minggu).")
        }
    }

    fun addRombel(nama: String, peran: String, guruNama: String, guruNip: String) {
        if (nama.isBlank() || peran.isBlank() || guruNama.isBlank()) {
            emitToast("Lengkapi nama rombel, peran guru, dan nama guru.")
            return
        }
        viewModelScope.launch {
            repository.addRombel(nama, peran, guruNama, guruNip)
            emitToast("Rombel \"${nama.trim()}\" berhasil ditambahkan!")
        }
    }

    fun deleteRombel(rombel: RombelEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteRombel(rombel.id)
            if (deleted) {
                emitToast("Rombel \"${rombel.nama}\" berhasil dihapus.")
            } else {
                emitToast("Minimal harus tersedia 1 Rombel aktif.")
            }
        }
    }

    fun addStudent(nis: String, nama: String, jk: String) {
        val cleanName = nama.trim()
        if (cleanName.isEmpty()) {
            emitToast("Nama lengkap siswa wajib diisi.")
            return
        }
        val state = uiState.value
        viewModelScope.launch {
            repository.addStudent(state.activeRombel.id, nis, cleanName, jk)
            emitToast("Siswa \"$cleanName\" berhasil ditambahkan ke ${state.activeRombel.nama}!")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student.id)
            emitToast("Data siswa berhasil dihapus.")
        }
    }

    fun clearActiveRombelStudents() {
        val state = uiState.value
        viewModelScope.launch {
            repository.clearStudentsInRombel(state.activeRombel.id)
            emitToast("Daftar siswa pada ${state.activeRombel.nama} telah dikosongkan.")
        }
    }

    fun saveProfile(
        sekolah: String,
        kelas: String,
        tahunAjaran: String,
        kota: String,
        kepsekNama: String,
        kepsekNip: String,
        guruNama: String,
        guruNip: String
    ) {
        viewModelScope.launch {
            repository.saveProfile(sekolah, kelas, tahunAjaran, kota, kepsekNama, kepsekNip, guruNama, guruNip)
            emitToast("Pengaturan profil sekolah berhasil disimpan!")
        }
    }

    fun exportExcelTemplateToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        XlsxHelper.writeTemplateXlsx(out)
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            emitToast(if (success) "Template Excel berhasil diunduh!" else "Gagal menyimpan template Excel.")
        }
    }

    fun importStudentsFromUri(context: Context, uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            val importedCount = withContext(Dispatchers.IO) {
                try {
                    val mime = context.contentResolver.getType(uri)
                    val rows = context.contentResolver.openInputStream(uri)?.use { input ->
                        XlsxHelper.parseStudentsFromStream(input, mime)
                    }.orEmpty()
                    if (rows.isEmpty()) 0 else repository.importStudents(state.activeRombel.id, rows)
                } catch (_: Exception) {
                    -1
                }
            }
            when {
                importedCount > 0 -> emitToast("Berhasil mengimpor $importedCount data siswa ke ${state.activeRombel.nama}!")
                importedCount == 0 -> emitToast("Tidak ditemukan kolom 'Nama Lengkap' yang valid pada file.")
                else -> emitToast("Gagal membaca file Excel/CSV. Pastikan format sesuai template.")
            }
        }
    }

    fun exportAnnualRecapExcelToUri(context: Context, uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        XlsxHelper.writeAnnualRecapXlsx(out, state.rekapYear, state.annualRows)
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            emitToast(
                if (success) "Rekap Tahunan ${state.activeRombel.nama} (${state.rekapYear}) berhasil diunduh!"
                else "Gagal menyimpan file Rekap Excel."
            )
        }
    }

    fun exportBackupJsonToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val json = repository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            emitToast(if (success) "File backup berhasil diunduh!" else "Gagal membuat file backup.")
        }
    }

    fun restoreBackupJsonFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: return@withContext false
                    repository.restoreBackupJson(text)
                } catch (_: Exception) {
                    false
                }
            }
            if (success) {
                _rekapYearInitialized.value = false
                emitToast("Seluruh data berhasil dipulihkan dari file backup!")
            } else {
                emitToast("Format file backup tidak valid atau rusak.")
            }
        }
    }

    fun printMonthlyPdf(context: Context) {
        val state = uiState.value
        PdfPrintHelper.printMonthlyAttendance(
            context = context,
            profile = state.profile,
            rombel = state.activeRombel,
            students = state.activeStudents,
            year = state.selectedYear,
            monthIndex = state.selectedMonth,
            attendanceMap = state.monthAttendanceMap,
            holidayDays = state.holidayDaysMap,
            holidayNote = state.holidayNote
        )
    }

    fun printAnnualRecapPdf(context: Context) {
        val state = uiState.value
        PdfPrintHelper.printAnnualRecap(
            context = context,
            profile = state.profile,
            rombel = state.activeRombel,
            year = state.rekapYear,
            rows = state.annualRows
        )
    }
}
