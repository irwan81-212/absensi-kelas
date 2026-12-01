package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.local.RombelEntity
import com.example.ui.components.ConfirmationDialog
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose600
import com.example.ui.viewmodel.AttendanceUiState

@Composable
fun RombelScreen(
    state: AttendanceUiState,
    onAddRombel: (String, String, String, String) -> Unit,
    onOpenRombelStudents: (String) -> Unit,
    onDeleteRombel: (RombelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var namaRombel by remember { mutableStateOf("") }
    var peranGuru by remember { mutableStateOf("") }
    var namaGuru by remember { mutableStateOf("") }
    var nipGuru by remember { mutableStateOf("") }
    var rombelToDelete by remember { mutableStateOf<RombelEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Add Rombel Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manajemen Anggota Rombel",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tambahkan rombel beserta guru kelas/mapel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Blue100
                        ) {
                            Text(
                                text = "${state.rombels.size} Rombel",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Blue700,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = namaRombel,
                        onValueChange = { namaRombel = it },
                        label = { Text("Nama Rombel / Kelas *") },
                        placeholder = { Text("Contoh: Kelas V-B / VI-A") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rombel_nama")
                    )
                    OutlinedTextField(
                        value = peranGuru,
                        onValueChange = { peranGuru = it },
                        label = { Text("Guru Kelas / Mapel *") },
                        placeholder = { Text("Contoh: Guru Kelas / Guru PJOK") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rombel_peran")
                    )
                    OutlinedTextField(
                        value = namaGuru,
                        onValueChange = { namaGuru = it },
                        label = { Text("Nama Guru *") },
                        placeholder = { Text("Nama lengkap beserta gelar") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rombel_guru_nama")
                    )
                    OutlinedTextField(
                        value = nipGuru,
                        onValueChange = { nipGuru = it },
                        label = { Text("NIP (Opsional)") },
                        placeholder = { Text("NIP Guru") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rombel_guru_nip")
                    )

                    Button(
                        onClick = {
                            if (namaRombel.isNotBlank() && peranGuru.isNotBlank() && namaGuru.isNotBlank()) {
                                onAddRombel(namaRombel, peranGuru, namaGuru, nipGuru)
                                namaRombel = ""
                                peranGuru = ""
                                namaGuru = ""
                                nipGuru = ""
                            } else {
                                onAddRombel(namaRombel, peranGuru, namaGuru, nipGuru)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("button_tambah_rombel")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Rombel")
                    }
                }
            }
        }

        // Rombel Cards
        items(state.rombels, key = { it.id }) { rombel ->
            val countSiswa = state.allStudents.count { it.rombelId == rombel.id }
            val isActive = rombel.id == state.activeRombel.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) Blue100.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    if (isActive) 1.5.dp else 1.dp,
                    if (isActive) Blue700.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("rombel_card_${rombel.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = rombel.nama,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            if (isActive) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Emerald100) {
                                    Text(
                                        text = "Aktif",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Emerald700,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Surface(shape = RoundedCornerShape(8.dp), color = Blue100) {
                            Text(
                                text = "$countSiswa Siswa",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Blue700,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "${rombel.peran} • ${rombel.guruNama}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        text = "NIP. ${rombel.guruNip.ifBlank { "-" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onOpenRombelStudents(rombel.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo700),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("button_kelola_siswa_${rombel.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Kelola Anggota Kelas")
                        }

                        IconButton(
                            onClick = { rombelToDelete = rombel },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("button_hapus_rombel_${rombel.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus Rombel ${rombel.nama}",
                                tint = Rose600
                            )
                        }
                    }
                }
            }
        }
    }

    rombelToDelete?.let { target ->
        ConfirmationDialog(
            title = "Hapus Rombel",
            message = "Hapus rombel \"${target.nama}\" beserta seluruh anggota kelas di dalamnya?",
            onConfirm = {
                onDeleteRombel(target)
                rombelToDelete = null
            },
            onDismiss = { rombelToDelete = null }
        )
    }
}
