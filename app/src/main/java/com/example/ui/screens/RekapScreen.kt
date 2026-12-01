package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.util.AnnualRecapExportRow
import com.example.data.util.CalendarUtils
import com.example.ui.components.CompactDropdownSelector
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
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose800
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.viewmodel.AttendanceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RekapScreen(
    state: AttendanceUiState,
    onSelectRombel: (String) -> Unit,
    onSelectRekapYear: (Int) -> Unit,
    onExportExcel: () -> Unit,
    onPrintPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Filter & Export Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactDropdownSelector(
                            label = "Rombel / Kelas",
                            selectedText = state.activeRombel.nama,
                            items = state.rombels,
                            itemText = { "${it.nama} (${it.peran}: ${it.guruNama})" },
                            onItemSelected = { onSelectRombel(it.id) },
                            testTag = "dropdown_rombel_rekap",
                            modifier = Modifier.weight(1.4f)
                        )
                        CompactDropdownSelector(
                            label = "Tahun Rekapitulasi",
                            selectedText = state.rekapYear.toString(),
                            items = CalendarUtils.TAHUN_OPTIONS,
                            itemText = { it.toString() },
                            onItemSelected = onSelectRekapYear,
                            testTag = "dropdown_tahun_rekap",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportExcel,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_export_rekap_excel")
                        ) {
                            Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unduh Rekap Excel")
                        }
                        Button(
                            onClick = onPrintPdf,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_print_rekap_pdf")
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cetak / PDF Rekap")
                        }
                    }
                }
            }
        }

        // 2x2 Summary KPI Cards
        if (state.annualRows.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnnualKpiCard("H", "Total Hadir (${state.rekapYear})", state.annualTotals.hadir, Emerald100, Emerald700, Modifier.weight(1f))
                        AnnualKpiCard("S", "Total Sakit (${state.rekapYear})", state.annualTotals.sakit, Amber100, Amber800, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnnualKpiCard("I", "Total Izin (${state.rekapYear})", state.annualTotals.izin, Blue100, Blue700, Modifier.weight(1f))
                        AnnualKpiCard("A", "Total Alfa (${state.rekapYear})", state.annualTotals.alfa, Rose100, Rose800, Modifier.weight(1f))
                    }
                }
            }
        }

        // Annual Recap Table
        item {
            if (state.annualRows.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = Blue600, modifier = Modifier.size(40.dp))
                        Text(
                            text = "Belum ada data siswa pada rombel ini untuk direkap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                AnnualRecapTableCard(rows = state.annualRows)
            }
        }
    }
}

@Composable
private fun AnnualKpiCard(
    badge: String,
    label: String,
    value: Int,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = fg
                    )
                }
            }
            Column {
                Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun AnnualRecapTableCard(rows: List<AnnualRecapExportRow>) {
    val hScroll = rememberScrollState()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            Row(modifier = Modifier.height(42.dp)) {
                RekapCell("No", 42.dp, 42.dp, Slate800, Color.White, TextAlign.Center, true)
                RekapCell("NIS / NISN", 105.dp, 42.dp, Slate800, Color.White, TextAlign.Start, true)
                RekapCell("Nama Lengkap Siswa", 180.dp, 42.dp, Slate800, Color.White, TextAlign.Start, true)
                RekapCell("L/P", 44.dp, 42.dp, Slate800, Color.White, TextAlign.Center, true)
                RekapCell("Hadir", 58.dp, 42.dp, Emerald700, Color.White, TextAlign.Center, true)
                RekapCell("Sakit", 58.dp, 42.dp, Amber800, Color.White, TextAlign.Center, true)
                RekapCell("Izin", 58.dp, 42.dp, Blue700, Color.White, TextAlign.Center, true)
                RekapCell("Alfa", 58.dp, 42.dp, Rose800, Color.White, TextAlign.Center, true)
                RekapCell("Total", 62.dp, 42.dp, Slate900, Color.White, TextAlign.Center, true)
                RekapCell("Hadir (%)", 82.dp, 42.dp, Indigo900, Color.White, TextAlign.Center, true)
            }

            rows.forEach { r ->
                Row(modifier = Modifier.height(44.dp)) {
                    RekapCell(r.no.toString(), 42.dp, 44.dp, Color.White, Slate600, TextAlign.Center)
                    RekapCell(r.nis.ifBlank { "-" }, 105.dp, 44.dp, Color.White, Slate700, TextAlign.Start)
                    RekapCell(r.nama, 180.dp, 44.dp, Color.White, Slate900, TextAlign.Start, true)
                    RekapCell(r.jk, 44.dp, 44.dp, Color.White, Slate700, TextAlign.Center)
                    RekapCell(r.hadir.toString(), 58.dp, 44.dp, Emerald50, Emerald700, TextAlign.Center, true)
                    RekapCell(r.sakit.toString(), 58.dp, 44.dp, Amber50, Amber800, TextAlign.Center, true)
                    RekapCell(r.izin.toString(), 58.dp, 44.dp, Color(0xFFEFF6FF), Blue700, TextAlign.Center, true)
                    RekapCell(r.alfa.toString(), 58.dp, 44.dp, Rose50, Rose800, TextAlign.Center, true)
                    RekapCell(r.totalHari.toString(), 62.dp, 44.dp, Color.White, Slate800, TextAlign.Center, true)
                    RekapCell(r.persentase, 82.dp, 44.dp, Color.White, Slate900, TextAlign.Center, true)
                }
            }
        }
    }
}

@Composable
private fun RekapCell(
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
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align
        )
    }
}
