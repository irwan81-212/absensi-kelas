package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.data.util.CalendarUtils
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.theme.Blue100
import com.example.ui.theme.Blue600
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate600
import com.example.ui.viewmodel.AttendanceUiState

@Composable
fun PengaturanScreen(
    state: AttendanceUiState,
    userEmail: String?,
    userDisplayName: String?,
    onSignOut: () -> Unit,
    onSaveProfile: (String, String, String, String, String, String, String, String) -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Profil, 1 = Backup & Restore
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AccountSyncCard(
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                onSignOut = onSignOut
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("segment_profil")
                ) {
                    Text("Profil Sekolah", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("segment_backup")
                ) {
                    Text("Backup & Restore", maxLines = 1)
                }
            }
        }

        if (selectedSection == 0) {
            item {
                ProfileSettingsCard(
                    state = state,
                    onSaveProfile = onSaveProfile
                )
            }
        } else {
            item {
                BackupRestoreSection(
                    state = state,
                    onExportBackupJson = onExportBackupJson,
                    onRestoreBackupJson = onRestoreBackupJson
                )
            }
        }

        // Attribution Footer Card matching HTML
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "© Irwan Maulana, S.Sos.I",
                        style = MaterialTheme.typography.labelLarge,
                        color = Slate600
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald100.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/6285717444395"))
                                context.startActivity(intent)
                            }
                            .testTag("button_whatsapp_footer")
                    ) {
                        Text(
                            text = "WhatsApp: 0857 1744 4395",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Emerald700,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSettingsCard(
    state: AttendanceUiState,
    onSaveProfile: (String, String, String, String, String, String, String, String) -> Unit
) {
    val p = state.profile
    var sekolah by remember(p.sekolah) { mutableStateOf(p.sekolah) }
    var kelas by remember(p.kelas) { mutableStateOf(p.kelas) }
    var tahunAjaran by remember(p.tahunAjaran) { mutableStateOf(p.tahunAjaran) }
    var kota by remember(p.kota) { mutableStateOf(p.kota) }
    var kepsekNama by remember(p.kepsekNama) { mutableStateOf(p.kepsekNama) }
    var kepsekNip by remember(p.kepsekNip) { mutableStateOf(p.kepsekNip) }
    var guruNama by remember(p.guruNama) { mutableStateOf(p.guruNama) }
    var guruNip by remember(p.guruNip) { mutableStateOf(p.guruNip) }

    LaunchedEffect(p) {
        sekolah = p.sekolah
        kelas = p.kelas
        tahunAjaran = p.tahunAjaran
        kota = p.kota
        kepsekNama = p.kepsekNama
        kepsekNip = p.kepsekNip
        guruNama = p.guruNama
        guruNip = p.guruNip
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = Blue100, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = Blue700)
                    }
                }
                Column {
                    Text("Profil Sekolah & Tahun Ajaran", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Data ini tampil otomatis pada kop dan tanda tangan cetak PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = sekolah,
                onValueChange = { sekolah = it },
                label = { Text("Nama Sekolah / Madrasah") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_prof_sekolah")
            )

            OutlinedTextField(
                value = kelas,
                onValueChange = { kelas = it },
                label = { Text("Kelas / Rombel Default") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_prof_kelas")
            )

            CompactDropdownSelector(
                label = "Tahun Ajaran (2026 s.d 2031)",
                selectedText = tahunAjaran,
                items = CalendarUtils.TAHUN_AJARAN_OPTIONS,
                itemText = { it },
                onItemSelected = { tahunAjaran = it },
                testTag = "dropdown_prof_tahun_ajaran"
            )

            OutlinedTextField(
                value = kota,
                onValueChange = { kota = it },
                label = { Text("Kota / Tempat Cetak Surat") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_prof_kota")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data Kepala Sekolah", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = kepsekNama,
                        onValueChange = { kepsekNama = it },
                        label = { Text("Nama Kepala Sekolah") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prof_kepsek_nama")
                    )
                    OutlinedTextField(
                        value = kepsekNip,
                        onValueChange = { kepsekNip = it },
                        label = { Text("NIP Kepala Sekolah") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prof_kepsek_nip")
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data Guru Kelas / Wali Kelas", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = guruNama,
                        onValueChange = { guruNama = it },
                        label = { Text("Nama Guru Kelas") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prof_guru_nama")
                    )
                    OutlinedTextField(
                        value = guruNip,
                        onValueChange = { guruNip = it },
                        label = { Text("NIP Guru Kelas") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_prof_guru_nip")
                    )
                }
            }

            Button(
                onClick = {
                    onSaveProfile(sekolah, kelas, tahunAjaran, kota, kepsekNama, kepsekNip, guruNama, guruNip)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("button_simpan_profil")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan Pengaturan Profil")
            }
        }
    }
}

@Composable
private fun BackupRestoreSection(
    state: AttendanceUiState,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Blue100, modifier = Modifier.size(42.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Backup, contentDescription = null, tint = Indigo700)
                        }
                    }
                    Column {
                        Text("Backup & Restore Data", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Cadangkan atau pulihkan seluruh data absensi dalam format .JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackupStatBox("Sekolah", state.profile.sekolah, Blue700, Modifier.weight(1f))
                    BackupStatBox("Total Rombel", "${state.rombels.size} Rombel", Indigo700, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackupStatBox("Total Siswa", "${state.allStudents.size} Siswa", Blue600, Modifier.weight(1f))
                    BackupStatBox("Kalender Libur", "${state.configuredHolidayMonthsCount} Bulan", Rose600, Modifier.weight(1f))
                }
            }
        }

        // Export Backup Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Emerald100, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = Emerald700)
                        }
                    }
                    Text("Backup Data (Unduh Cadangan)", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = "Unduh salinan lengkap data aplikasi dalam format .JSON ke perangkat Anda (kompatibel dengan versi web HTML).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onExportBackupJson,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("button_unduh_backup")
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Unduh File Backup (.JSON)")
                }
            }
        }

        // Restore Backup Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = Blue100, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = Blue700)
                        }
                    }
                    Text("Restore Data (Pulihkan)", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = "Pilih file backup .JSON yang pernah diunduh sebelumnya untuk memulihkan seluruh profil, siswa, absensi, dan kalender libur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRestoreBackupJson,
                    colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("button_restore_backup")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih File Backup & Restore")
                }
            }
        }
    }
}

@Composable
private fun BackupStatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AccountSyncCard(
    userEmail: String?,
    userDisplayName: String?,
    onSignOut: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = Blue100, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = Blue700, modifier = Modifier.size(26.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Akun Guru Google",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userEmail?.takeIf { it.isNotBlank() } ?: "Tersambung dengan Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Emerald100
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = Emerald700,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Cloud Aktif",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Emerald700
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose600),
                border = BorderStroke(1.dp, Rose600.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("button_sign_out")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar Akun (Sign Out)")
            }
        }
    }
}
