package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.FirestoreAttendanceRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOut
import com.example.ui.components.AppTopBanner
import com.example.ui.components.ConfirmationDialog
import com.example.ui.screens.AbsensiScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.RekapScreen
import com.example.ui.screens.RombelScreen
import com.example.ui.screens.SiswaScreen
import com.example.ui.theme.AbsensiSiswaTheme
import com.example.ui.theme.Blue600
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.viewmodel.AttendanceScreenState
import com.example.ui.viewmodel.AttendanceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ABSENSI("absensi", "Absensi", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    REKAP("rekap", "Rekap", Icons.Filled.Assessment, Icons.Outlined.Assessment),
    ROMBEL("rombel", "Rombel", Icons.Filled.Groups, Icons.Outlined.Groups),
    SISWA("siswa", "Siswa", Icons.Filled.School, Icons.Outlined.School),
    PENGATURAN("pengaturan", "Profil", Icons.Filled.Badge, Icons.Outlined.Badge)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbsensiSiswaTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val viewModel: AttendanceViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(
                            app.getString(R.string.firestore_database_id)
                        )
                        AttendanceViewModel(
                            repository = FirestoreAttendanceRepository(db),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            AbsensiSiswaApp(
                viewModel = viewModel,
                userEmail = user.email,
                userDisplayName = user.displayName,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
fun AbsensiSiswaApp(
    viewModel: AttendanceViewModel,
    userEmail: String?,
    userDisplayName: String?,
    onSignOut: () -> Unit
) {
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.ABSENSI) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back press from secondary tabs returns to Absensi tab
    BackHandler(enabled = currentTab != AppTab.ABSENSI) {
        currentTab = AppTab.ABSENSI
    }

    // Storage Access Framework launchers (zero-permission)
    val templateExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) viewModel.exportExcelTemplateToUri(context, uri)
    }

    val studentImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importStudentsFromUri(context, uri)
    }

    val recapExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) viewModel.exportAnnualRecapExcelToUri(context, uri)
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupJsonToUri(context, uri)
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    when (val current = screenState) {
        is AttendanceScreenState.Loading -> {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .safeDrawingPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(color = Blue600)
                        Text(
                            text = "Memuat data absensi cloud...",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = userEmail ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        is AttendanceScreenState.Error -> {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .safeDrawingPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(14.dp), color = Rose100, modifier = Modifier.size(56.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = Rose600, modifier = Modifier.size(30.dp))
                                }
                            }
                            Text(
                                text = "Gagal Memuat Data Cloud",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = viewModel::retrySync,
                                colors = ButtonDefaults.buttonColors(containerColor = Blue600),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("button_retry_sync")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Coba Lagi")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("button_error_sign_out")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Keluar Akun")
                            }
                        }
                    }
                }
            }
        }

        is AttendanceScreenState.Success -> {
            val state = current.data
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("rail_tab_${tab.route}")
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppTopBanner(
                                profile = state.profile,
                                activeRombel = state.activeRombel,
                                studentCount = state.activeStudents.size
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(max = 1080.dp)
                            ) {
                                when (currentTab) {
                                    AppTab.ABSENSI -> AbsensiScreen(
                                        state = state,
                                        onSelectRombel = viewModel::selectRombel,
                                        onSelectPeriod = viewModel::selectPeriod,
                                        onToggleCell = viewModel::toggleAttendanceCell,
                                        onSetStatus = viewModel::setAttendanceStatus,
                                        onFillColumnPresent = viewModel::fillColumnPresent,
                                        onMarkAllPresentToday = viewModel::markAllPresentToday,
                                        onSaveHolidayConfig = viewModel::saveHolidayConfig,
                                        onResetHolidayConfig = viewModel::resetMonthHolidays,
                                        onPrintPdf = { viewModel.printMonthlyPdf(context) },
                                        onNavigateToSiswa = { currentTab = AppTab.SISWA }
                                    )

                                    AppTab.REKAP -> RekapScreen(
                                        state = state,
                                        onSelectRombel = viewModel::selectRombel,
                                        onSelectRekapYear = viewModel::selectRekapYear,
                                        onExportExcel = {
                                            val rombelSlug = state.activeRombel.nama.replace(Regex("[^a-zA-Z0-9]"), "_")
                                            recapExportLauncher.launch("Rekap_Absensi_${rombelSlug}_${state.rekapYear}.xlsx")
                                        },
                                        onPrintPdf = { viewModel.printAnnualRecapPdf(context) }
                                    )

                                    AppTab.ROMBEL -> RombelScreen(
                                        state = state,
                                        onAddRombel = viewModel::addRombel,
                                        onOpenRombelStudents = { rombelId ->
                                            viewModel.selectRombel(rombelId)
                                            currentTab = AppTab.SISWA
                                        },
                                        onDeleteRombel = viewModel::deleteRombel
                                    )

                                    AppTab.SISWA -> SiswaScreen(
                                        state = state,
                                        onSelectRombel = viewModel::selectRombel,
                                        onDownloadTemplate = {
                                            templateExportLauncher.launch("Template_Anggota_Kelas.xlsx")
                                        },
                                        onImportExcel = {
                                            studentImportLauncher.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                    "application/vnd.ms-excel",
                                                    "text/csv",
                                                    "text/comma-separated-values",
                                                    "application/octet-stream"
                                                )
                                            )
                                        },
                                        onClearStudents = viewModel::clearActiveRombelStudents,
                                        onAddStudent = viewModel::addStudent,
                                        onDeleteStudent = viewModel::deleteStudent
                                    )

                                    AppTab.PENGATURAN -> PengaturanScreen(
                                        state = state,
                                        userEmail = userEmail,
                                        userDisplayName = userDisplayName,
                                        onSignOut = { showSignOutConfirm = true },
                                        onSaveProfile = viewModel::saveProfile,
                                        onExportBackupJson = {
                                            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                            val schoolSlug = state.profile.sekolah.replace(Regex("[^a-zA-Z0-9]"), "_")
                                            backupExportLauncher.launch("Backup_Absensi_${schoolSlug}_$dateStamp.json")
                                        },
                                        onRestoreBackupJson = {
                                            backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        ConfirmationDialog(
            title = "Pulihkan Data Backup",
            message = "Data saat ini akan digantikan dengan data dari file backup yang Anda pilih. Lanjutkan?",
            onConfirm = {
                viewModel.restoreBackupJsonFromUri(context, uri)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }

    if (showSignOutConfirm) {
        ConfirmationDialog(
            title = "Keluar Akun Google",
            message = "Apakah Anda yakin ingin keluar dari akun ${userEmail ?: "saat ini"}? Data tetap tersimpan aman di cloud.",
            onConfirm = {
                showSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}
