package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudentEntity
import com.example.data.util.CalendarUtils
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.components.HolidayCalendarModalSheet
import com.example.ui.theme.Amber100
import com.example.ui.theme.Amber50
import com.example.ui.theme.Amber800
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue600
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo900
import com.example.ui.theme.Orange100
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose200
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose800
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.viewmodel.AttendanceUiState
import com.example.ui.viewmodel.MonthlyRecapSummary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbsensiScreen(
    state: AttendanceUiState,
    onSelectRombel: (String) -> Unit,
    onSelectPeriod: (Int, Int) -> Unit,
    onToggleCell: (String, Int) -> Unit,
    onSetStatus: (String, Int, String) -> Unit,
    onFillColumnPresent: (Int) -> Unit,
    onMarkAllPresentToday: () -> Unit,
    onSaveHolidayConfig: (Map<Int, Boolean>, String) -> Unit,
    onResetHolidayConfig: () -> Unit,
    onPrintPdf: () -> Unit,
    onNavigateToSiswa: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHolidaySheet by remember { mutableStateOf(false) }
    var useDailyQuickMode by remember { mutableStateOf(false) }
    val daysCount = CalendarUtils.getDaysInMonth(state.selectedYear, state.selectedMonth)
    var quickDay by remember(state.selectedYear, state.selectedMonth) { mutableIntStateOf(1) }
    if (quickDay > daysCount) quickDay = daysCount

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Filter Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactDropdownSelector(
                        label = "Rombel / Kelas",
                        selectedText = "${state.activeRombel.nama} (${state.activeRombel.peran}: ${state.activeRombel.guruNama})",
                        items = state.rombels,
                        itemText = { "${it.nama} (${it.peran}: ${it.guruNama})" },
                        onItemSelected = { onSelectRombel(it.id) },
                        testTag = "dropdown_rombel_absensi"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactDropdownSelector(
                            label = "1. Pilih Tahun",
                            selectedText = state.selectedYear.toString(),
                            items = CalendarUtils.TAHUN_OPTIONS,
                            itemText = { it.toString() },
                            onItemSelected = { y -> onSelectPeriod(y, state.selectedMonth) },
                            testTag = "dropdown_tahun_absensi",
                            modifier = Modifier.weight(1f)
                        )
                        CompactDropdownSelector(
                            label = "2. Pilih Bulan",
                            selectedText = CalendarUtils.NAMA_BULAN.getOrElse(state.selectedMonth) { "Januari" },
                            items = CalendarUtils.NAMA_BULAN.indices.toList(),
                            itemText = { CalendarUtils.NAMA_BULAN[it] },
                            onItemSelected = { m -> onSelectPeriod(state.selectedYear, m) },
                            testTag = "dropdown_bulan_absensi",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Quick Action Buttons
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showHolidaySheet = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Rose50,
                                contentColor = Rose800
                            ),
                            border = BorderStroke(1.dp, Rose200),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_edit_holiday")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EditCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Kalender Libur")
                        }

                        OutlinedButton(
                            onClick = onMarkAllPresentToday,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Emerald50,
                                contentColor = Emerald700
                            ),
                            border = BorderStroke(1.dp, Emerald100),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_hadir_semua_hari_ini")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Hadir Semua")
                        }

                        Button(
                            onClick = onPrintPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_cetak_pdf_absensi")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Cetak / PDF")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Legend + Mode Toggle
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendBadge("✓ = Hadir", Emerald100, Emerald700)
                            LegendBadge("S = Sakit", Amber100, Amber800)
                            LegendBadge("I = Izin", Blue100, Blue700)
                            LegendBadge("A = Alfa", Rose100, Rose800)
                            LegendBadge("Merah = Libur", Rose600, Color.White)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !useDailyQuickMode,
                                onClick = { useDailyQuickMode = false },
                                label = { Text("Tabel Bulanan") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.GridView,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chip_mode_tabel")
                            )
                            FilterChip(
                                selected = useDailyQuickMode,
                                onClick = { useDailyQuickMode = true },
                                label = { Text("Input Per Hari") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chip_mode_harian")
                            )
                        }
                    }
                }
            }
        }

        // Empty State or Grid / Daily Mode
        if (state.activeStudents.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Belum ada siswa",
                            tint = Blue600,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Daftar siswa pada ${state.activeRombel.nama} masih kosong",
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tambahkan siswa secara manual atau impor Excel pada menu Anggota Kelas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onNavigateToSiswa,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_goto_siswa_empty")
                        ) {
                            Text("Buka Anggota Kelas")
                        }
                    }
                }
            }
        } else if (!useDailyQuickMode) {
            item {
                MonthlyAttendanceMatrixCard(
                    year = state.selectedYear,
                    monthIndex = state.selectedMonth,
                    students = state.activeStudents,
                    monthAttendanceMap = state.monthAttendanceMap,
                    holidayDaysMap = state.holidayDaysMap,
                    onToggleCell = onToggleCell,
                    onFillColumnPresent = onFillColumnPresent
                )
            }
        } else {
            item {
                QuickDaySelectorCard(
                    year = state.selectedYear,
                    monthIndex = state.selectedMonth,
                    selectedDay = quickDay,
                    daysCount = daysCount,
                    isHoliday = CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, quickDay, state.holidayDaysMap),
                    onSelectDay = { quickDay = it },
                    onFillAllPresent = { onFillColumnPresent(quickDay) }
                )
            }
            itemsIndexed(state.activeStudents, key = { _, s -> s.id }) { idx, student ->
                val isHoliday = CalendarUtils.isDayHoliday(state.selectedYear, state.selectedMonth, quickDay, state.holidayDaysMap)
                val status = state.monthAttendanceMap[student.id]?.get(quickDay).orEmpty()
                DailyStudentQuickRow(
                    index = idx + 1,
                    student = student,
                    currentStatus = status,
                    isHoliday = isHoliday,
                    onSetStatus = { newStatus ->
                        onSetStatus(student.id, quickDay, if (status == newStatus) "" else newStatus)
                    }
                )
            }
        }

        // Monthly Recapitulation Card
        item {
            MonthlyRecapCard(recap = state.monthlyRecap)
        }
    }

    if (showHolidaySheet) {
        HolidayCalendarModalSheet(
            year = state.selectedYear,
            monthIndex = state.selectedMonth,
            initialCustomDays = state.holidayDaysMap,
            initialNote = state.holidayNote,
            onSave = { daysMap, note ->
                onSaveHolidayConfig(daysMap, note)
                showHolidaySheet = false
            },
            onResetDefault = {
                onResetHolidayConfig()
            },
            onDismiss = { showHolidaySheet = false }
        )
    }
}

@Composable
private fun LegendBadge(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MonthlyAttendanceMatrixCard(
    year: Int,
    monthIndex: Int,
    students: List<StudentEntity>,
    monthAttendanceMap: Map<String, Map<Int, String>>,
    holidayDaysMap: Map<Int, Boolean>,
    onToggleCell: (String, Int) -> Unit,
    onFillColumnPresent: (Int) -> Unit
) {
    val daysCount = CalendarUtils.getDaysInMonth(year, monthIndex)
    val monthName = CalendarUtils.NAMA_BULAN.getOrElse(monthIndex) { "Januari" }.uppercase()
    val horizontalScroll = rememberScrollState()

    val noWidth = 34.dp
    val nameWidth = 142.dp
    val dayCellWidth = 38.dp
    val sumCellWidth = 34.dp
    val headerRowHeight = 32.dp
    val dayHeaderHeight = 40.dp
    val rowHeight = 44.dp

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column {
            Text(
                text = "Ketuk kotak tanggal untuk ubah status (✓ → S → I → A), atau ketuk angka tanggal untuk isi Hadir penuh.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Sticky Left Columns (No + Nama) + Horizontally Scrollable Day Columns & S/I/A
            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed Left Column
                Column(modifier = Modifier.width(noWidth + nameWidth)) {
                    // 3-row equivalent header height
                    Row(
                        modifier = Modifier
                            .height(headerRowHeight * 2 + dayHeaderHeight)
                            .background(Slate800)
                    ) {
                        GridHeaderBox("No", noWidth, headerRowHeight * 2 + dayHeaderHeight, Slate800, Color.White)
                        GridHeaderBox("Nama Siswa", nameWidth, headerRowHeight * 2 + dayHeaderHeight, Slate800, Color.White, TextAlign.Start)
                    }

                    students.forEachIndexed { idx, student ->
                        Row(modifier = Modifier.height(rowHeight)) {
                            GridTextCell(
                                text = "${idx + 1}",
                                width = noWidth,
                                height = rowHeight,
                                bg = Color.White,
                                fg = Slate600,
                                align = TextAlign.Center
                            )
                            GridTextCell(
                                text = student.nama,
                                width = nameWidth,
                                height = rowHeight,
                                bg = Color.White,
                                fg = Slate900,
                                align = TextAlign.Start,
                                bold = true
                            )
                        }
                    }
                }

                // Scrollable Days + Totals
                Column(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                    // Row 1: TAHUN + Jumlah
                    Row(modifier = Modifier.height(headerRowHeight)) {
                        GridHeaderBox(
                            text = "TAHUN $year",
                            width = dayCellWidth * daysCount,
                            height = headerRowHeight,
                            bg = Indigo900,
                            fg = Color.White
                        )
                        GridHeaderBox(
                            text = "Jumlah",
                            width = sumCellWidth * 3,
                            height = headerRowHeight,
                            bg = Slate900,
                            fg = Color.White
                        )
                    }
                    // Row 2: BULAN + S/I/A subheader filler
                    Row(modifier = Modifier.height(headerRowHeight)) {
                        GridHeaderBox(
                            text = "BULAN: $monthName",
                            width = dayCellWidth * daysCount,
                            height = headerRowHeight,
                            bg = Blue700,
                            fg = Color.White
                        )
                        GridHeaderBox("S", sumCellWidth, headerRowHeight, Amber100, Amber800)
                        GridHeaderBox("I", sumCellWidth, headerRowHeight, Blue100, Blue700)
                        GridHeaderBox("A", sumCellWidth, headerRowHeight, Rose100, Rose800)
                    }
                    // Row 3: Days 1..N + S/I/A
                    Row(modifier = Modifier.height(dayHeaderHeight)) {
                        for (d in 1..daysCount) {
                            val isHol = CalendarUtils.isDayHoliday(year, monthIndex, d, holidayDaysMap)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(dayCellWidth)
                                    .height(dayHeaderHeight)
                                    .background(if (isHol) Rose600 else Slate100)
                                    .border(0.5.dp, if (isHol) Rose800 else Slate300)
                                    .then(
                                        if (!isHol) Modifier.clickable { onFillColumnPresent(d) }
                                        else Modifier
                                    )
                                    .testTag("day_header_$d")
                            ) {
                                Text(
                                    text = d.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHol) Color.White else Slate700
                                )
                            }
                        }
                        GridHeaderBox("S", sumCellWidth, dayHeaderHeight, Amber100, Amber800)
                        GridHeaderBox("I", sumCellWidth, dayHeaderHeight, Blue100, Blue700)
                        GridHeaderBox("A", sumCellWidth, dayHeaderHeight, Rose100, Rose800)
                    }

                    // Student Data Rows
                    students.forEach { student ->
                        val stuMap = monthAttendanceMap[student.id].orEmpty()
                        var countS = 0
                        var countI = 0
                        var countA = 0
                        Row(modifier = Modifier.height(rowHeight)) {
                            for (d in 1..daysCount) {
                                val isHol = CalendarUtils.isDayHoliday(year, monthIndex, d, holidayDaysMap)
                                if (isHol) {
                                    Box(
                                        modifier = Modifier
                                            .width(dayCellWidth)
                                            .height(rowHeight)
                                            .background(Rose500)
                                            .border(0.5.dp, Rose600)
                                    )
                                } else {
                                    val st = stuMap[d].orEmpty()
                                    when (st) {
                                        "S" -> countS++
                                        "I" -> countI++
                                        "A" -> countA++
                                    }
                                    val (bg, fg, sym) = when (st) {
                                        "H" -> Triple(Emerald100, Emerald700, "✓")
                                        "S" -> Triple(Amber100, Amber800, "S")
                                        "I" -> Triple(Blue100, Blue700, "I")
                                        "A" -> Triple(Rose200, Rose800, "A")
                                        else -> Triple(Color.White, Slate500, "·")
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .width(dayCellWidth)
                                            .height(rowHeight)
                                            .background(bg)
                                            .border(0.5.dp, Slate200)
                                            .clickable { onToggleCell(student.id, d) }
                                            .testTag("cell_${student.id}_$d")
                                    ) {
                                        Text(
                                            text = sym,
                                            fontSize = 13.sp,
                                            fontWeight = if (st.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                            color = fg
                                        )
                                    }
                                }
                            }
                            GridTextCell(countS.toString(), sumCellWidth, rowHeight, Amber50, Amber800, TextAlign.Center, bold = true)
                            GridTextCell(countI.toString(), sumCellWidth, rowHeight, Color(0xFFEFF6FF), Blue700, TextAlign.Center, bold = true)
                            GridTextCell(countA.toString(), sumCellWidth, rowHeight, Rose50, Rose800, TextAlign.Center, bold = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridHeaderBox(
    text: String,
    width: Dp,
    height: Dp,
    bg: Color,
    fg: Color,
    align: TextAlign = TextAlign.Center
) {
    Box(
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .border(0.5.dp, Slate700.copy(alpha = 0.35f))
            .padding(horizontal = 6.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
    }
}

@Composable
private fun GridTextCell(
    text: String,
    width: Dp,
    height: Dp,
    bg: Color,
    fg: Color,
    align: TextAlign,
    bold: Boolean = false
) {
    Box(
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center,
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bg)
            .border(0.5.dp, Slate200)
            .padding(horizontal = 6.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
    }
}

@Composable
private fun QuickDaySelectorCard(
    year: Int,
    monthIndex: Int,
    selectedDay: Int,
    daysCount: Int,
    isHoliday: Boolean,
    onSelectDay: (Int) -> Unit,
    onFillAllPresent: () -> Unit
) {
    val monthName = CalendarUtils.NAMA_BULAN.getOrElse(monthIndex) { "Januari" }
    val dow = CalendarUtils.getDayOfWeekZeroBased(year, monthIndex, selectedDay)
    val dayLabel = CalendarUtils.NAMA_HARI_SINGKAT.getOrElse(dow) { "" }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (selectedDay > 1) onSelectDay(selectedDay - 1) },
                    enabled = selectedDay > 1
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Hari Sebelumnya")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$dayLabel, $selectedDay $monthName $year",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isHoliday) {
                        Text(
                            text = "HARI LIBUR (TERKUNCI)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Rose600
                        )
                    }
                }
                IconButton(
                    onClick = { if (selectedDay < daysCount) onSelectDay(selectedDay + 1) },
                    enabled = selectedDay < daysCount
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Hari Berikutnya")
                }
            }

            if (!isHoliday) {
                Button(
                    onClick = onFillAllPresent,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tandai Semua Hadir (✓) Tanggal $selectedDay")
                }
            }
        }
    }
}

@Composable
private fun DailyStudentQuickRow(
    index: Int,
    student: StudentEntity,
    currentStatus: String,
    isHoliday: Boolean,
    onSetStatus: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Slate100,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = index.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Slate700
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.nama,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (student.nis.isNotBlank()) {
                        Text(
                            text = "NIS: ${student.nis} • ${student.jk}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStatusPill("Hadir ✓", "H", currentStatus, Emerald100, Emerald700, !isHoliday, Modifier.weight(1f)) { onSetStatus("H") }
                QuickStatusPill("Sakit S", "S", currentStatus, Amber100, Amber800, !isHoliday, Modifier.weight(1f)) { onSetStatus("S") }
                QuickStatusPill("Izin I", "I", currentStatus, Blue100, Blue700, !isHoliday, Modifier.weight(1f)) { onSetStatus("I") }
                QuickStatusPill("Alfa A", "A", currentStatus, Rose200, Rose800, !isHoliday, Modifier.weight(1f)) { onSetStatus("A") }
            }
        }
    }
}

@Composable
private fun QuickStatusPill(
    label: String,
    code: String,
    currentStatus: String,
    activeBg: Color,
    activeFg: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val selected = currentStatus == code
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeBg else Slate100,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeFg else Slate200),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (!enabled) Slate500 else if (selected) activeFg else Slate700,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MonthlyRecapCard(recap: MonthlyRecapSummary) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "REKAPITULASI ABSENSI SISWA (${recap.monthName.uppercase()})",
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Orange100, RoundedCornerShape(8.dp))
                    .border(1.dp, Slate300, RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RecapMetricColumn("Sakit", "${recap.sakitCount}", "${recap.sakitPercent}%")
                RecapMetricColumn("Ijin", "${recap.izinCount}", "${recap.izinPercent}%")
                RecapMetricColumn("Alpa", "${recap.alfaCount}", "${recap.alfaPercent}%")
                RecapMetricColumn("Total", "${recap.totalAbsentCount}", "${recap.totalAbsentPercent}%", bold = true)
            }

            val noteStr = if (recap.holidayNote.isNotBlank()) " • Ket. Libur: ${recap.holidayNote}" else ""
            Text(
                text = "Hari Efektif: ${recap.effectiveDays} hari • Jumlah Siswa: ${recap.totalStudents} siswa$noteStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Rumus %: (Jumlah Ketidakhadiran ÷ (Jumlah Siswa × Hari Efektif)) × 100%",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
    }
}

@Composable
private fun RecapMetricColumn(title: String, count: String, pct: String, bold: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Slate800)
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold),
            color = Slate900
        )
        Text(text = pct, style = MaterialTheme.typography.labelSmall, color = Slate600)
    }
}
