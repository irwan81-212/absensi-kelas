package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayMonthEntity
import com.example.data.local.RombelEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.StudentEntity
import com.example.data.util.CalendarUtils
import com.example.data.util.ImportedStudentRow
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreAttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "id_${System.currentTimeMillis()}" }
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<SchoolProfileEntity?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        SchoolProfileFs::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toEntity()
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRombels(userId: String): Flow<List<RombelEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$userId/rombels"
        emitAll(
            userDoc(userId).collection("rombels").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RombelFs::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toEntity() }.sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudents(userId: String): Flow<List<StudentEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$userId/students"
        emitAll(
            userDoc(userId).collection("students").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudentFs::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toEntity() }.sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttendance(userId: String): Flow<List<AttendanceEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$userId/attendance"
        emitAll(
            userDoc(userId).collection("attendance").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecordFs::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toEntity() }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHolidays(userId: String): Flow<List<HolidayMonthEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$userId/holidays"
        emitAll(
            userDoc(userId).collection("holidays").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HolidayMonthFs::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toEntity() }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user seed rejected." }
            val profileSnap = userDoc(uid).get().await()
            if (profileSnap.exists()) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            val profilePayload = mapOf(
                "userId" to uid,
                "sekolah" to "SDN Klender 03 Pg.",
                "kelas" to "Kelas V-A",
                "tahunAjaran" to "2026/2027",
                "kota" to "Jakarta",
                "kepsekNama" to "Ovi Oktavia, M.Pd",
                "kepsekNip" to "198810142011012009",
                "guruNama" to "Irwan Maulana, S.Sos.I",
                "guruNip" to "198111102025211162",
                "activeRombelId" to "r_default",
                "selectedYear" to 2026L,
                "selectedMonth" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(userDoc(uid), profilePayload)

            val rombelRef = userDoc(uid).collection("rombels").document("r_default")
            batch.set(
                rombelRef,
                mapOf(
                    "userId" to uid,
                    "nama" to "Kelas V-A",
                    "peran" to "Guru Kelas",
                    "guruNama" to "Irwan Maulana, S.Sos.I",
                    "guruNip" to "198111102025211162",
                    "sortOrder" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val initialStudents = listOf(
                Triple("s1", "2026001", "Aditya Pratama" to "L"),
                Triple("s2", "2026002", "Aisyah Putri Rahmadani" to "P"),
                Triple("s3", "2026003", "Bima Sakti Nugroho" to "L"),
                Triple("s4", "2026004", "Citra Kirana Dewi" to "P"),
                Triple("s5", "2026005", "Dimas Anggara Putra" to "L")
            )
            initialStudents.forEachIndexed { idx, (stuId, nis, nameGender) ->
                val stuRef = userDoc(uid).collection("students").document(stuId)
                batch.set(
                    stuRef,
                    mapOf(
                        "userId" to uid,
                        "rombelId" to "r_default",
                        "nis" to nis,
                        "nama" to nameGender.first,
                        "jk" to nameGender.second,
                        "sortOrder" to idx.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            path = "users/$uid (seed batch)"
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveRombel(rombelId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeRombelId = sanitizeId(rombelId)
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "activeRombelId" to safeRombelId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSelectedPeriod(year: Int, month: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanYear = year.coerceIn(2020, 2100).toLong()
            val cleanMonth = month.coerceIn(0, 11).toLong()
            userDoc(uid).update(
                mapOf(
                    "selectedYear" to cleanYear,
                    "selectedMonth" to cleanMonth,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAttendanceCell(year: Int, month: Int, day: Int, studentId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeStuId = sanitizeId(studentId)
            val recordId = "${year}_${month}_${day}_$safeStuId"
            val docRef = userDoc(uid).collection("attendance").document(recordId)
            path = docRef.path

            val snap = docRef.get().await()
            val currentStatus = if (snap.exists()) snap.getString("status").orEmpty() else ""
            val nextStatus = CalendarUtils.nextStatus(currentStatus)

            if (nextStatus.isEmpty()) {
                if (snap.exists()) docRef.delete().await()
            } else if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "year" to year.toLong(),
                        "month" to month.toLong(),
                        "day" to day.toLong(),
                        "studentId" to safeStuId,
                        "status" to nextStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setAttendanceStatus(
        year: Int,
        month: Int,
        day: Int,
        studentId: String,
        status: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeStuId = sanitizeId(studentId)
            val recordId = "${year}_${month}_${day}_$safeStuId"
            val docRef = userDoc(uid).collection("attendance").document(recordId)
            path = docRef.path

            val snap = docRef.get().await()
            if (status.isEmpty()) {
                if (snap.exists()) docRef.delete().await()
            } else {
                require(status in listOf("H", "S", "I", "A")) { "Invalid attendance status: $status" }
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "status" to status,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "year" to year.toLong(),
                            "month" to month.toLong(),
                            "day" to day.toLong(),
                            "studentId" to safeStuId,
                            "status" to status,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleColumnPresent(
        year: Int,
        month: Int,
        day: Int,
        students: List<StudentEntity>,
        currentDayStatuses: Map<String, String>
    ): Result<Boolean> {
        var path = "users"
        return try {
            val uid = requireUserId()
            if (students.isEmpty()) return Result.success(false)
            val allPresent = students.all { currentDayStatuses[it.id] == "H" }
            val attCol = userDoc(uid).collection("attendance")
            path = attCol.path

            val existingDocs = attCol
                .whereEqualTo("year", year.toLong())
                .whereEqualTo("month", month.toLong())
                .whereEqualTo("day", day.toLong())
                .get()
                .await()
                .documents
                .associateBy { it.id }

            val batch = db.batch()
            if (allPresent) {
                students.forEach { stu ->
                    val recordId = "${year}_${month}_${day}_${sanitizeId(stu.id)}"
                    if (existingDocs.containsKey(recordId)) {
                        batch.delete(attCol.document(recordId))
                    }
                }
            } else {
                students.forEach { stu ->
                    val safeStuId = sanitizeId(stu.id)
                    val recordId = "${year}_${month}_${day}_$safeStuId"
                    val docRef = attCol.document(recordId)
                    if (existingDocs.containsKey(recordId)) {
                        batch.update(
                            docRef,
                            mapOf(
                                "status" to "H",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "year" to year.toLong(),
                                "month" to month.toLong(),
                                "day" to day.toLong(),
                                "studentId" to safeStuId,
                                "status" to "H",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            batch.commit().await()
            Result.success(!allPresent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHolidayMonth(periodKey: String, daysMap: Map<Int, Boolean>, note: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeKey = sanitizeId(periodKey)
            val docRef = userDoc(uid).collection("holidays").document(safeKey)
            path = docRef.path

            val stringDays = daysMap.mapKeys { it.key.toString() }
            val cleanNote = note.trim().take(300)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "note" to cleanNote,
                        "days" to stringDays,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "periodKey" to safeKey,
                        "note" to cleanNote,
                        "days" to stringDays,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetHolidayMonth(periodKey: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeKey = sanitizeId(periodKey)
            val docRef = userDoc(uid).collection("holidays").document(safeKey)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addRombel(
        nama: String,
        peran: String,
        guruNama: String,
        guruNip: String,
        nextSortOrder: Int
    ): Result<RombelEntity> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanNama = nama.trim().take(80)
            val cleanPeran = peran.trim().take(80)
            val cleanGuruNama = guruNama.trim().take(120)
            val cleanGuruNip = guruNip.trim().take(40)
            require(cleanNama.isNotEmpty() && cleanPeran.isNotEmpty() && cleanGuruNama.isNotEmpty()) {
                "Nama rombel, peran guru, dan nama guru wajib diisi."
            }

            val newId = "r_${System.currentTimeMillis()}"
            val docRef = userDoc(uid).collection("rombels").document(newId)
            path = docRef.path

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "nama" to cleanNama,
                    "peran" to cleanPeran,
                    "guruNama" to cleanGuruNama,
                    "guruNip" to cleanGuruNip,
                    "sortOrder" to nextSortOrder.coerceAtLeast(0).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "activeRombelId" to newId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(RombelEntity(newId, cleanNama, cleanPeran, cleanGuruNama, cleanGuruNip, nextSortOrder))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRombel(rombelId: String, currentRombels: List<RombelEntity>, activeRombelId: String): Result<Boolean> {
        var path = "users"
        return try {
            val uid = requireUserId()
            if (currentRombels.size <= 1) return Result.success(false)
            val safeRombelId = sanitizeId(rombelId)
            path = "users/$uid/rombels/$safeRombelId"

            val studentsSnap = userDoc(uid).collection("students")
                .whereEqualTo("rombelId", safeRombelId)
                .get()
                .await()
            val studentIds = studentsSnap.documents.map { it.id }.toSet()

            val attDocs = if (studentIds.isNotEmpty()) {
                userDoc(uid).collection("attendance").get().await().documents
                    .filter { doc -> doc.getString("studentId") in studentIds }
            } else {
                emptyList()
            }

            val refsToDelete = buildList {
                add(userDoc(uid).collection("rombels").document(safeRombelId))
                studentsSnap.documents.forEach { add(it.reference) }
                attDocs.forEach { add(it.reference) }
            }

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            if (activeRombelId == rombelId) {
                val nextRombel = currentRombels.firstOrNull { it.id != rombelId }
                if (nextRombel != null) {
                    userDoc(uid).update(
                        mapOf(
                            "activeRombelId" to nextRombel.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(rombelId: String, nis: String, nama: String, jk: String, nextSortOrder: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanNama = nama.trim().take(120)
            require(cleanNama.isNotEmpty()) { "Nama lengkap siswa wajib diisi." }
            val safeRombelId = sanitizeId(rombelId)
            val cleanNis = nis.trim().take(40)
            val cleanJk = if (jk.uppercase().startsWith("P")) "P" else "L"
            val studentId = "s_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
            val docRef = userDoc(uid).collection("students").document(studentId)
            path = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "rombelId" to safeRombelId,
                    "nis" to cleanNis,
                    "nama" to cleanNama,
                    "jk" to cleanJk,
                    "sortOrder" to nextSortOrder.coerceAtLeast(0).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun importStudents(rombelId: String, rows: List<ImportedStudentRow>, startSortOrder: Int): Result<Int> {
        var path = "users"
        return try {
            val uid = requireUserId()
            if (rows.isEmpty()) return Result.success(0)
            val safeRombelId = sanitizeId(rombelId)
            val studentsCol = userDoc(uid).collection("students")
            path = studentsCol.path

            val stamp = System.currentTimeMillis()
            val validRows = rows.filter { it.nama.trim().isNotEmpty() }
            validRows.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, row ->
                    val globalIdx = chunkIdx * 400 + idx
                    val docRef = studentsCol.document("imp_${stamp}_$globalIdx")
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "rombelId" to safeRombelId,
                            "nis" to row.nis.trim().take(40),
                            "nama" to row.nama.trim().take(120),
                            "jk" to if (row.jk.uppercase().startsWith("P")) "P" else "L",
                            "sortOrder" to (startSortOrder + globalIdx).coerceAtLeast(0).toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(validRows.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(studentId)
            val docRef = userDoc(uid).collection("students").document(safeId)
            path = docRef.path

            val attDocs = userDoc(uid).collection("attendance")
                .whereEqualTo("studentId", safeId)
                .get()
                .await()
                .documents

            val allRefs = listOf(docRef) + attDocs.map { it.reference }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearStudentsInRombel(rombelId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeRombelId = sanitizeId(rombelId)
            path = "users/$uid/students"

            val studentsSnap = userDoc(uid).collection("students")
                .whereEqualTo("rombelId", safeRombelId)
                .get()
                .await()
            val studentIds = studentsSnap.documents.map { it.id }.toSet()
            if (studentIds.isEmpty()) return Result.success(Unit)

            val attDocs = userDoc(uid).collection("attendance").get().await().documents
                .filter { it.getString("studentId") in studentIds }

            val allRefs = studentsSnap.documents.map { it.reference } + attDocs.map { it.reference }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        sekolah: String,
        kelas: String,
        tahunAjaran: String,
        kota: String,
        kepsekNama: String,
        kepsekNip: String,
        guruNama: String,
        guruNip: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanSekolah = sekolah.trim().ifBlank { "SDN Klender 03 Pg." }.take(120)
            val cleanKelas = kelas.trim().ifBlank { "Kelas V-A" }.take(80)
            val cleanTahunAjaran = tahunAjaran.trim().ifBlank { "2026/2027" }.take(20)
            val cleanKota = kota.trim().ifBlank { "Jakarta" }.take(80)
            val cleanKepsekNama = kepsekNama.trim().take(120)
            val cleanKepsekNip = kepsekNip.trim().take(40)
            val cleanGuruNama = guruNama.trim().take(120)
            val cleanGuruNip = guruNip.trim().take(40)

            val batch = db.batch()
            batch.update(
                userDoc(uid),
                mapOf(
                    "sekolah" to cleanSekolah,
                    "kelas" to cleanKelas,
                    "tahunAjaran" to cleanTahunAjaran,
                    "kota" to cleanKota,
                    "kepsekNama" to cleanKepsekNama,
                    "kepsekNip" to cleanKepsekNip,
                    "guruNama" to cleanGuruNama,
                    "guruNip" to cleanGuruNip,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val defRombelRef = userDoc(uid).collection("rombels").document("r_default")
            val defSnap = defRombelRef.get().await()
            if (defSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "nama" to cleanKelas,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanGuruNama.isNotEmpty()) updates["guruNama"] = cleanGuruNama
                if (cleanGuruNip.isNotEmpty()) updates["guruNip"] = cleanGuruNip
                batch.update(defRombelRef, updates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(
        profile: SchoolProfileEntity,
        rombels: List<RombelEntity>,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
        holidays: List<HolidayMonthEntity>
    ): String {
        val profileObj = JSONObject().apply {
            put("sekolah", profile.sekolah)
            put("kelas", profile.kelas)
            put("tahunAjaran", profile.tahunAjaran)
            put("kota", profile.kota)
            put("kepsekNama", profile.kepsekNama)
            put("kepsekNip", profile.kepsekNip)
            put("guruNama", profile.guruNama)
            put("guruNip", profile.guruNip)
        }

        val rombelsArr = JSONArray()
        rombels.forEach { r ->
            rombelsArr.put(JSONObject().apply {
                put("id", r.id)
                put("nama", r.nama)
                put("peran", r.peran)
                put("guruNama", r.guruNama)
                put("guruNip", r.guruNip)
            })
        }

        val studentsArr = JSONArray()
        students.forEach { s ->
            studentsArr.put(JSONObject().apply {
                put("id", s.id)
                put("rombelId", s.rombelId)
                put("nis", s.nis)
                put("nama", s.nama)
                put("jk", s.jk)
            })
        }

        val attendanceObj = JSONObject()
        attendance.groupBy { "${it.year}-${it.month}" }.forEach { (periodKey, listInPeriod) ->
            val periodObj = JSONObject()
            listInPeriod.groupBy { it.studentId }.forEach { (studentId, records) ->
                val stuObj = JSONObject()
                records.forEach { rec -> stuObj.put(rec.day.toString(), rec.status) }
                periodObj.put(studentId, stuObj)
            }
            attendanceObj.put(periodKey, periodObj)
        }

        val holidaysObj = JSONObject()
        holidays.forEach { h ->
            val hObj = JSONObject()
            val daysObj = try {
                JSONObject(h.daysJson.ifBlank { "{}" })
            } catch (_: Exception) {
                JSONObject()
            }
            hObj.put("days", daysObj)
            hObj.put("note", h.note)
            holidaysObj.put(h.periodKey, hObj)
        }

        val dataObj = JSONObject().apply {
            put("profile", profileObj)
            put("rombels", rombelsArr)
            put("activeRombelId", profile.activeRombelId)
            put("students", studentsArr)
            put("attendance", attendanceObj)
            put("customHolidays", holidaysObj)
            put("selectedYear", profile.selectedYear)
            put("selectedMonth", profile.selectedMonth)
        }

        val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        return JSONObject().apply {
            put("appName", "Sistem Absensi Siswa Digital")
            put("version", "1.0")
            put("exportedAt", isoNow)
            put("data", dataObj)
        }.toString(2)
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Boolean> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val root = JSONObject(jsonText)
            val data = if (root.has("data")) root.getJSONObject("data") else root
            if (!data.has("profile") || !data.has("students")) return Result.success(false)

            val pObj = data.getJSONObject("profile")
            val rombelsArr = data.optJSONArray("rombels")
            val rombels = mutableListOf<RombelEntity>()
            if (rombelsArr != null && rombelsArr.length() > 0) {
                for (i in 0 until rombelsArr.length()) {
                    val r = rombelsArr.getJSONObject(i)
                    rombels.add(
                        RombelEntity(
                            id = sanitizeId(r.optString("id", "r_$i")),
                            nama = r.optString("nama", "Kelas V-A").ifBlank { "Kelas V-A" }.take(80),
                            peran = r.optString("peran", "Guru Kelas").ifBlank { "Guru Kelas" }.take(80),
                            guruNama = r.optString("guruNama", "Guru").ifBlank { "Guru" }.take(120),
                            guruNip = r.optString("guruNip", "").take(40),
                            sortOrder = i
                        )
                    )
                }
            } else {
                rombels.add(
                    RombelEntity(
                        id = "r_default",
                        nama = pObj.optString("kelas", "Kelas V-A").ifBlank { "Kelas V-A" }.take(80),
                        peran = "Guru Kelas",
                        guruNama = pObj.optString("guruNama", "Guru").ifBlank { "Guru" }.take(120),
                        guruNip = pObj.optString("guruNip", "").take(40),
                        sortOrder = 0
                    )
                )
            }

            val activeRombelId = sanitizeId(data.optString("activeRombelId", rombels.first().id))
                .takeIf { id -> rombels.any { it.id == id } } ?: rombels.first().id

            val studentsArr = data.getJSONArray("students")
            val students = mutableListOf<StudentEntity>()
            for (i in 0 until studentsArr.length()) {
                val s = studentsArr.getJSONObject(i)
                val nama = s.optString("nama", "").trim().take(120)
                if (nama.isNotEmpty()) {
                    students.add(
                        StudentEntity(
                            id = sanitizeId(s.optString("id", "s_$i")),
                            rombelId = sanitizeId(s.optString("rombelId", "r_default")),
                            nis = s.optString("nis", "").take(40),
                            nama = nama,
                            jk = if (s.optString("jk", "L").uppercase().startsWith("P")) "P" else "L",
                            sortOrder = i
                        )
                    )
                }
            }

            val attendanceList = mutableListOf<AttendanceEntity>()
            val attObj = data.optJSONObject("attendance")
            if (attObj != null) {
                val periodKeys = attObj.keys()
                while (periodKeys.hasNext()) {
                    val periodKey = periodKeys.next()
                    val parts = periodKey.split("-")
                    val y = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 2020..2100 } ?: continue
                    val m = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..11 } ?: continue
                    val periodVal = attObj.optJSONObject(periodKey) ?: continue
                    val stuKeys = periodVal.keys()
                    while (stuKeys.hasNext()) {
                        val stuId = sanitizeId(stuKeys.next())
                        val stuVal = periodVal.optJSONObject(stuId) ?: continue
                        val dayKeys = stuVal.keys()
                        while (dayKeys.hasNext()) {
                            val dayStr = dayKeys.next()
                            val dayInt = dayStr.toIntOrNull()?.takeIf { it in 1..31 } ?: continue
                            val status = stuVal.optString(dayStr, "")
                            if (status in listOf("H", "S", "I", "A")) {
                                attendanceList.add(AttendanceEntity(y, m, dayInt, stuId, status))
                            }
                        }
                    }
                }
            }

            val holidayList = mutableListOf<Pair<String, Pair<String, Map<String, Boolean>>>>()
            val holObj = data.optJSONObject("customHolidays")
            if (holObj != null) {
                val keys = holObj.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val safeKey = sanitizeId(rawKey)
                    val cfg = holObj.optJSONObject(rawKey) ?: continue
                    val daysObj = cfg.optJSONObject("days") ?: JSONObject()
                    val note = cfg.optString("note", "").take(300)
                    val daysMap = mutableMapOf<String, Boolean>()
                    val dKeys = daysObj.keys()
                    while (dKeys.hasNext()) {
                        val dk = dKeys.next()
                        daysMap[dk] = daysObj.optBoolean(dk, false)
                    }
                    holidayList.add(safeKey to (note to daysMap))
                }
            }

            // Delete existing subcollection docs in batches
            val existingDocs = buildList {
                addAll(userDoc(uid).collection("rombels").get().await().documents)
                addAll(userDoc(uid).collection("students").get().await().documents)
                addAll(userDoc(uid).collection("attendance").get().await().documents)
                addAll(userDoc(uid).collection("holidays").get().await().documents)
            }
            existingDocs.chunked(400).forEach { chunk ->
                val delBatch = db.batch()
                chunk.forEach { delBatch.delete(it.reference) }
                delBatch.commit().await()
            }

            // Upsert profile (preserving createdAt if doc already exists)
            val existingProfile = userDoc(uid).get().await()
            val cleanSekolah = pObj.optString("sekolah", "SDN Klender 03 Pg.").ifBlank { "SDN Klender 03 Pg." }.take(120)
            val cleanKelas = pObj.optString("kelas", "Kelas V-A").ifBlank { "Kelas V-A" }.take(80)
            val cleanTahunAjaran = pObj.optString("tahunAjaran", "2026/2027").ifBlank { "2026/2027" }.take(20)
            val cleanKota = pObj.optString("kota", "Jakarta").ifBlank { "Jakarta" }.take(80)
            val cleanSelectedYear = data.optInt("selectedYear", 2026).coerceIn(2020, 2100).toLong()
            val cleanSelectedMonth = data.optInt("selectedMonth", 0).coerceIn(0, 11).toLong()

            if (existingProfile.exists()) {
                userDoc(uid).update(
                    mapOf(
                        "sekolah" to cleanSekolah,
                        "kelas" to cleanKelas,
                        "tahunAjaran" to cleanTahunAjaran,
                        "kota" to cleanKota,
                        "kepsekNama" to pObj.optString("kepsekNama", "").take(120),
                        "kepsekNip" to pObj.optString("kepsekNip", "").take(40),
                        "guruNama" to pObj.optString("guruNama", "").take(120),
                        "guruNip" to pObj.optString("guruNip", "").take(40),
                        "activeRombelId" to activeRombelId,
                        "selectedYear" to cleanSelectedYear,
                        "selectedMonth" to cleanSelectedMonth,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "sekolah" to cleanSekolah,
                        "kelas" to cleanKelas,
                        "tahunAjaran" to cleanTahunAjaran,
                        "kota" to cleanKota,
                        "kepsekNama" to pObj.optString("kepsekNama", "").take(120),
                        "kepsekNip" to pObj.optString("kepsekNip", "").take(40),
                        "guruNama" to pObj.optString("guruNama", "").take(120),
                        "guruNip" to pObj.optString("guruNip", "").take(40),
                        "activeRombelId" to activeRombelId,
                        "selectedYear" to cleanSelectedYear,
                        "selectedMonth" to cleanSelectedMonth,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Write restored subcollections in chunks
            val writeOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            rombels.forEach { r ->
                writeOps.add(
                    userDoc(uid).collection("rombels").document(r.id) to mapOf(
                        "userId" to uid,
                        "nama" to r.nama,
                        "peran" to r.peran,
                        "guruNama" to r.guruNama,
                        "guruNip" to r.guruNip,
                        "sortOrder" to r.sortOrder.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            students.forEach { s ->
                writeOps.add(
                    userDoc(uid).collection("students").document(s.id) to mapOf(
                        "userId" to uid,
                        "rombelId" to s.rombelId,
                        "nis" to s.nis,
                        "nama" to s.nama,
                        "jk" to s.jk,
                        "sortOrder" to s.sortOrder.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            attendanceList.forEach { a ->
                val recId = "${a.year}_${a.month}_${a.day}_${a.studentId}"
                writeOps.add(
                    userDoc(uid).collection("attendance").document(recId) to mapOf(
                        "userId" to uid,
                        "year" to a.year.toLong(),
                        "month" to a.month.toLong(),
                        "day" to a.day.toLong(),
                        "studentId" to a.studentId,
                        "status" to a.status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            holidayList.forEach { (key, noteDays) ->
                writeOps.add(
                    userDoc(uid).collection("holidays").document(key) to mapOf(
                        "userId" to uid,
                        "periodKey" to key,
                        "note" to noteDays.first,
                        "days" to noteDays.second,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            writeOps.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
            }

            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
