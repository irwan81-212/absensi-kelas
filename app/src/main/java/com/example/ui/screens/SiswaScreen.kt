package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.StudentEntity
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.components.ConfirmationDialog
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue600
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Pink100
import com.example.ui.theme.Pink700
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose200
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose600
import com.example.ui.theme.Sky100
import com.example.ui.theme.Sky700
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate700
import com.example.ui.viewmodel.AttendanceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiswaScreen(
    state: AttendanceUiState,
    onSelectRombel: (String) -> Unit,
    onDownloadTemplate: () -> Unit,
    onImportExcel: () -> Unit,
    onClearStudents: () -> Unit,
    onAddStudent: (String, String, String) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var nisInput by remember { mutableStateOf("") }
    var namaInput by remember { mutableStateOf("") }
    var jkInput by remember { mutableStateOf("L") }
    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Rombel & Excel Toolbar Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactDropdownSelector(
                        label = "Rombel Aktif",
                        selectedText = "${state.activeRombel.nama} (${state.activeRombel.peran}: ${state.activeRombel.guruNama})",
                        items = state.rombels,
                        itemText = { "${it.nama} (${it.peran}: ${it.guruNama})" },
                        onItemSelected = { onSelectRombel(it.id) },
                        testTag = "dropdown_rombel_siswa"
                    )

                    Text(
                        text = "NIP. ${state.activeRombel.guruNip.ifBlank { "-" }} • ${state.activeStudents.size} Siswa terdaftar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadTemplate,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Emerald50,
                                contentColor = Emerald700
                            ),
                            border = BorderStroke(1.dp, Emerald100),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_download_template")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Template Excel")
                        }

                        Button(
                            onClick = onImportExcel,
                            colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_import_excel")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Excel/CSV")
                        }

                        if (state.activeStudents.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showClearConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Rose50,
                                    contentColor = Rose600
                                ),
                                border = BorderStroke(1.dp, Rose200),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("button_kosongkan_siswa")
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kosongkan")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Add Student Manual Form
                    Text(
                        text = "Tambah Siswa Satuan",
                        style = MaterialTheme.typography.titleSmall
                    )

                    OutlinedTextField(
                        value = nisInput,
                        onValueChange = { nisInput = it },
                        label = { Text("NIS / NISN") },
                        placeholder = { Text("Contoh: 2026006") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_siswa_nis")
                    )

                    OutlinedTextField(
                        value = namaInput,
                        onValueChange = { namaInput = it },
                        label = { Text("Nama Lengkap Siswa *") },
                        placeholder = { Text("Masukkan nama lengkap siswa") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_siswa_nama")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Jenis Kelamin:", style = MaterialTheme.typography.labelLarge)
                        FilterChip(
                            selected = jkInput == "L",
                            onClick = { jkInput = "L" },
                            label = { Text("Laki-laki (L)") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_jk_l")
                        )
                        FilterChip(
                            selected = jkInput == "P",
                            onClick = { jkInput = "P" },
                            label = { Text("Perempuan (P)") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_jk_p")
                        )
                    }

                    Button(
                        onClick = {
                            if (namaInput.isNotBlank()) {
                                onAddStudent(nisInput, namaInput, jkInput)
                                nisInput = ""
                                namaInput = ""
                            } else {
                                onAddStudent(nisInput, namaInput, jkInput)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("button_tambah_siswa")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Siswa")
                    }
                }
            }
        }

        // Roster Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Peserta Didik Terdaftar",
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(shape = RoundedCornerShape(16.dp), color = Blue100) {
                    Text(
                        text = "${state.activeStudents.size} Siswa",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Blue700,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Empty or Student Cards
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = Blue600, modifier = Modifier.size(40.dp))
                        Text(
                            text = "Belum ada siswa terdaftar di rombel ini. Tambahkan secara manual atau impor dari file Excel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(state.activeStudents, key = { _, s -> s.id }) { idx, student ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate100,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Slate700
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.nama,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "NIS: ${student.nis.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (student.jk == "P") Pink100 else Sky100
                        ) {
                            Text(
                                text = student.jk,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (student.jk == "P") Pink700 else Sky700,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = { studentToDelete = student },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("button_hapus_siswa_${student.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus ${student.nama}",
                                tint = Rose600
                            )
                        }
                    }
                }
            }
        }
    }

    studentToDelete?.let { target ->
        ConfirmationDialog(
            title = "Hapus Siswa",
            message = "Apakah Anda yakin ingin menghapus ${target.nama} dari daftar kelas?",
            onConfirm = {
                onDeleteStudent(target)
                studentToDelete = null
            },
            onDismiss = { studentToDelete = null }
        )
    }

    if (showClearConfirm) {
        ConfirmationDialog(
            title = "Kosongkan Anggota Kelas",
            message = "Semua daftar siswa di rombel ${state.activeRombel.nama} akan dihapus. Lanjutkan?",
            onConfirm = {
                onClearStudents()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
