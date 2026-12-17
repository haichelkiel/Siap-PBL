package com.example.aplikasiaplikasiusulanmahasiswav.data

import android.content.Context
import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.StudentRecord
import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SampleDataRepository {

    const val CAMPUS_NAME = SeedData.CAMPUS_NAME
    const val CAMPUS_SHORT = SeedData.CAMPUS_SHORT
    const val CAMPUS_DOMAIN = SeedData.CAMPUS_DOMAIN

    data class AccountDiagnostic(
        val found: Boolean,
        val isActive: Boolean,
        val name: String,
        val roleLabel: String,
        val detail: String
    )

    private var storage: PblStorage = InMemoryPblStorage()
    private var isInitializedWithContext = false

    val registeredStudents = linkedMapOf<String, StudentRecord>()
    val registeredUsers = mutableListOf<User>()
    private val proposals = mutableListOf<Proposal>()
    private val showcases = mutableListOf<PblShowcase>()

    val showcaseList: List<PblShowcase>
        get() = showcases.toList()

    var currentUser: User = SeedData.initialUsers().first()
        private set

    var isLoggedIn: Boolean = false
        private set

    val advisorsList: List<String> get() = SeedData.advisorsList
    val categoriesList: List<String> get() = SeedData.categoriesList
    val durationsList: List<String> get() = SeedData.durationsList
    val departmentClusters: List<String> get() = SeedData.departmentClusters

    init {
        initWithStorage(InMemoryPblStorage())
    }

    fun init(context: Context) {
        if (isInitializedWithContext) return
        isInitializedWithContext = true
        initWithStorage(AndroidPblStorage(context.applicationContext))
    }

    internal fun initWithStorage(pblStorage: PblStorage) {
        storage = pblStorage
        seedIfNeeded()
        reloadFromStorage()
    }

    private fun seedIfNeeded() {
        if (storage.isSeeded()) return

        SeedData.initialStudents().forEach { storage.upsertStudent(it) }
        SeedData.initialUsers().forEach { storage.upsertUser(it) }
        //storage.insertSeedProposals(SeedData.initialProposals())
        storage.insertShowcases(SeedData.initialShowcases())
        storage.markSeeded()
    }

    private fun reloadFromStorage() {
        registeredStudents.clear()
        storage.getAllStudents().forEach { registeredStudents[it.nim] = it }

        registeredUsers.clear()
        registeredUsers.addAll(storage.getAllUsers())

        proposals.clear()
        proposals.addAll(storage.getAllProposals())

        showcases.clear()
        showcases.addAll(storage.getAllShowcases())

        restoreSession()
    }

    private fun restoreSession() {
        val savedLoggedIn = storage.isLoggedIn()
        val savedUserId = storage.getLoggedInUserId()
        if (savedLoggedIn && !savedUserId.isNullOrBlank()) {
            val matched = registeredUsers.firstOrNull { it.id == savedUserId && it.isActive }
            if (matched != null) {
                currentUser = matched
                isLoggedIn = true
                return
            }
        }
        isLoggedIn = false
        currentUser = registeredUsers.firstOrNull() ?: SeedData.initialUsers().first()
        if (savedLoggedIn) {
            storage.saveSession(false, null)
        }
    }

    fun setActiveSession(user: User) {
        currentUser = user
        isLoggedIn = true
        storage.saveSession(true, user.id)
        
        // Persist update to storage
        storage.upsertUser(user)
        
        // Update local cache
        val idx = registeredUsers.indexOfFirst { it.id == user.id }
        if (idx >= 0) {
            registeredUsers[idx] = user
        } else {
            registeredUsers.add(user)
        }
    }

    fun updateCurrentUserPhoto(photoBase64: String?) {
        if (!isLoggedIn) return
        val updated = currentUser.copy(photoBase64 = photoBase64)
        currentUser = updated
        storage.upsertUser(updated)
        val idx = registeredUsers.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            registeredUsers[idx] = updated
        }
    }

    fun logout() {
        isLoggedIn = false
        currentUser = registeredUsers.firstOrNull() ?: SeedData.initialUsers().first()
        storage.saveSession(false, null)
    }

    fun getProposals(): List<Proposal> = proposals.toList()

    fun addProposal(proposal: Proposal) {
        proposals.removeAll { it.id == proposal.id }
        proposals.add(0, proposal)
        storage.insertProposalAtTop(proposal)
    }

    fun updateProposal(updated: Proposal): Boolean {
        val idx = proposals.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            proposals[idx] = updated
            storage.updateProposal(updated)
            return true
        }
        return false
    }

    fun deleteProposal(proposalId: String): Boolean {
        val removed = proposals.removeAll { it.id == proposalId }
        if (removed) {
            storage.deleteProposal(proposalId)
        }
        return removed
    }

    fun reviewProposal(proposalId: String, newStatus: Proposal.Status, notes: String): Boolean {
        val idx = proposals.indexOfFirst { it.id == proposalId }
        if (idx < 0) return false
        val existing = proposals[idx]
        val nextStep = when (newStatus) {
            Proposal.Status.DISETUJUI -> 4
            Proposal.Status.PERLU_REVISI -> 3
            Proposal.Status.DITOLAK -> 3
            Proposal.Status.MENUNGGU_REVIEW -> 2
        }
        val nextKanban = when (newStatus) {
            Proposal.Status.DISETUJUI -> "Active Sprint (Board KANBAN Dibuka)"
            Proposal.Status.PERLU_REVISI -> "Revisi Proposal (Menunggu Perbaikan Mahasiswa)"
            Proposal.Status.DITOLAK -> "Arsip (Ditolak)"
            Proposal.Status.MENUNGGU_REVIEW -> "Verifikasi Administrasi"
        }
        val updated = existing.copy(
            status = newStatus,
            reviewNotes = notes,
            timelineStep = nextStep,
            kanbanProgress = nextKanban
        )
        proposals[idx] = updated
        storage.updateProposal(updated)
        return true
    }

    fun findStudentByNim(nim: String): StudentRecord? {
        val trimmed = nim.trim().uppercase(Locale.getDefault())
        if (trimmed.isEmpty()) return null
        return registeredStudents.entries.firstOrNull {
            it.key.equals(trimmed, ignoreCase = true)
        }?.value
    }

    fun inferStudyProgramFromNim(nim: String): Pair<String, String> {
        val clean = nim.trim().uppercase(Locale.getDefault())
        return when {
            clean.contains("16") || clean.startsWith("2316") ->
                "D4 Teknologi Rekayasa Perangkat Lunak" to "Teknologi & Informatika"
            clean.contains("14") || clean.startsWith("2314") ->
                "D4 Pengelolaan Perkebunan" to "Pertanian & Perkebunan"
            clean.contains("11") || clean.startsWith("2311") ->
                "D3 Pengelolaan Hutan" to "Kehutanan & Lingkungan"
            clean.contains("15") || clean.startsWith("2315") ->
                "D4 Teknologi Rekayasa Geomatika dan Survei" to "Geomatika & Pangan"
            clean.contains("13") || clean.startsWith("2313") ->
                "D4 Teknologi Rekayasa Pangan" to "Geomatika & Pangan"
            else ->
                "D4 Teknologi Rekayasa Perangkat Lunak" to "Teknologi & Informatika"
        }
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        val atIdx = trimmed.indexOf('@')
        val dotIdx = trimmed.lastIndexOf('.')
        return atIdx > 0 && dotIdx > atIdx + 1 && dotIdx < trimmed.length - 1 && !trimmed.contains(' ')
    }

    /**
     * Validates password rules shown on SIAP-PBL Register:
     * minimum 8 characters, at least 1 uppercase, 1 lowercase, and 1 number.
     */
    fun isValidPassword(password: String): Boolean {
        if (password.length < 8) return false
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        return hasUpper && hasLower && hasDigit
    }

    sealed class AuthResult {
        data class Success(val user: User) : AuthResult()
        data class PendingActivation(val user: User, val message: String) : AuthResult()
        data class Error(val message: String) : AuthResult()
    }

    fun authenticate(userTypeIndex: Int, idOrEmail: String, password: String): AuthResult {
        val identifier = idOrEmail.trim()
        if (userTypeIndex <= 0) {
            return AuthResult.Error("Silakan pilih Jenis User terlebih dahulu.")
        }
        if (identifier.isEmpty()) {
            return AuthResult.Error("ID Learning / NIM / Email wajib diisi.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Password wajib diisi.")
        }

        val matchedUser = registeredUsers.firstOrNull {
            it.nimOrKtp.equals(identifier, ignoreCase = true) ||
                it.email.equals(identifier, ignoreCase = true) ||
                it.name.equals(identifier, ignoreCase = true)
        }

        if (matchedUser != null) {
            if (!matchedUser.isActive) {
                val msg = if (matchedUser.role == User.Role.MITRA_INDUSTRI) {
                    "Akun Mitra Industri '${matchedUser.name}' masih menunggu persetujuan pihak $CAMPUS_NAME (1-3 hari kerja)."
                } else {
                    "Akun Mahasiswa '${matchedUser.name}' belum diaktifkan oleh Ketua Jurusan / Sekjur / Koordinator Prodi $CAMPUS_SHORT."
                }
                return AuthResult.PendingActivation(matchedUser, msg)
            }
            if (matchedUser.password != password) {
                return AuthResult.Error("Password yang Anda masukkan tidak sesuai.")
            }
            setActiveSession(matchedUser)
            return AuthResult.Success(matchedUser)
        }

        val student = findStudentByNim(identifier)
        if (student != null) {
            if (!student.isActive) {
                return AuthResult.PendingActivation(
                    User(
                        id = "PENDING-${student.nim}",
                        name = student.name,
                        email = student.email,
                        role = User.Role.MAHASISWA,
                        nimOrKtp = student.nim,
                        prodiOrCompany = student.studyProgram,
                        jabatan = "Mahasiswa",
                        isActive = false
                    ),
                    "NIM ${student.nim} (${student.name}) terdaftar di ${student.studyProgram}, namun belum diaktifkan oleh Jurusan $CAMPUS_SHORT."
                )
            }
            val user = User(
                id = "USR-${student.nim}",
                name = student.name,
                email = student.email,
                role = User.Role.MAHASISWA,
                nimOrKtp = student.nim,
                prodiOrCompany = student.studyProgram,
                jabatan = "Mahasiswa",
                password = password,
                isActive = true
            )
            registeredUsers.removeAll { it.id == user.id }
            registeredUsers.add(user)
            storage.upsertUser(user)
            setActiveSession(user)
            return AuthResult.Success(user)
        }

        if (userTypeIndex == 2 && identifier.equals("dosen", ignoreCase = true)) {
            val dosen = registeredUsers.firstOrNull { it.role == User.Role.DOSEN }
            if (dosen != null) {
                setActiveSession(dosen)
                return AuthResult.Success(dosen)
            }
        }
        if (userTypeIndex == 3 && identifier.equals("mitra", ignoreCase = true)) {
            val mitra = registeredUsers.firstOrNull { it.role == User.Role.MITRA_INDUSTRI }
            if (mitra != null) {
                setActiveSession(mitra)
                return AuthResult.Success(mitra)
            }
        }

        return AuthResult.Error(
            "Akun '$identifier' tidak ditemukan di basis data $CAMPUS_SHORT. Gunakan 'Check Akun Login' atau lakukan 'Register Eksternal'."
        )
    }

    fun checkAccountStatus(roleLabel: String, idOrEmail: String): AccountDiagnostic {
        val query = idOrEmail.trim()
        val userMatch = registeredUsers.firstOrNull {
            it.nimOrKtp.equals(query, ignoreCase = true) ||
                it.email.equals(query, ignoreCase = true)
        }
        if (userMatch != null) {
            val statusDesc = if (userMatch.isActive) {
                "AKUN AKTIF — Siap digunakan untuk Sign In pada portal SIAP-PBL $CAMPUS_SHORT."
            } else if (userMatch.role == User.Role.MITRA_INDUSTRI) {
                "MENUNGGU PERSETUJUAN — Akun Mitra Industri sedang ditinjau admin $CAMPUS_SHORT (estimasi 1 - 3 hari kerja)."
            } else {
                "BELUM AKTIF — Silakan hubungi Ketua Jurusan, Sekjur, atau Koordinator Prodi untuk aktivasi akun."
            }
            return AccountDiagnostic(
                found = true,
                isActive = userMatch.isActive,
                name = userMatch.name,
                roleLabel = userMatch.role.label,
                detail = "Nama: ${userMatch.name}\nJenis: ${userMatch.role.label} ($roleLabel)\nUnit/Prodi: ${userMatch.prodiOrCompany}\nEmail: ${userMatch.email}\n\nStatus: $statusDesc"
            )
        }

        val studentMatch = findStudentByNim(query)
        if (studentMatch != null) {
            val statusDesc = if (studentMatch.isActive) {
                "AKUN AKTIF (Dapat digunakan untuk Sign In & Mengajukan Usulan Proyek)."
            } else {
                "BELUM DIAKTIFKAN JURUSAN — Hubungi Ketua Jurusan / Sekjur / Koordinator Prodi ${studentMatch.department}."
            }
            return AccountDiagnostic(
                found = true,
                isActive = studentMatch.isActive,
                name = studentMatch.name,
                roleLabel = "Mahasiswa $CAMPUS_SHORT",
                detail = "NIM: ${studentMatch.nim}\nNama: ${studentMatch.name}\nProgram Studi: ${studentMatch.studyProgram}\nJurusan: ${studentMatch.department}\n\nStatus: $statusDesc"
            )
        }

        return AccountDiagnostic(
            found = false,
            isActive = false,
            name = "",
            roleLabel = roleLabel,
            detail = "ID '$query' ($roleLabel) belum terdaftar di basis data SIAP-PBL $CAMPUS_NAME.\n\nSolusi: Silakan lakukan pendaftaran melalui menu 'Register Eksternal' atau hubungi Helpdesk SIAP-PBL $CAMPUS_SHORT."
        )
    }

    fun registerStudent(
        nim: String,
        name: String,
        studyProgram: String,
        email: String,
        password: String
    ): User {
        val cleanNim = nim.trim().uppercase(Locale.getDefault())
        val existingStudent = findStudentByNim(cleanNim)
        val (inferredProdi, inferredDept) = inferStudyProgramFromNim(cleanNim)
        val finalName = name.ifBlank { existingStudent?.name ?: "Mahasiswa $cleanNim" }
        val finalProdi = studyProgram.ifBlank { existingStudent?.studyProgram ?: inferredProdi }

        val studentRecord = StudentRecord(
            nim = cleanNim,
            name = finalName,
            studyProgram = finalProdi,
            department = existingStudent?.department ?: inferredDept,
            email = email,
            isActive = true
        )
        registeredStudents[cleanNim] = studentRecord
        storage.upsertStudent(studentRecord)

        val user = User(
            id = "USR-$cleanNim",
            name = finalName,
            email = email,
            role = User.Role.MAHASISWA,
            nimOrKtp = cleanNim,
            prodiOrCompany = finalProdi,
            jabatan = "Mahasiswa",
            password = password,
            isActive = true
        )
        registeredUsers.removeAll { it.nimOrKtp.equals(cleanNim, ignoreCase = true) }
        registeredUsers.add(user)
        storage.deleteUsersMatching(cleanNim, null)
        storage.upsertUser(user)
        setActiveSession(user)
        return user
    }

    fun registerMitra(
        nik: String,
        name: String,
        company: String,
        jabatan: String,
        email: String,
        password: String
    ): User {
        val user = User(
            id = "MTR-$nik",
            name = name,
            email = email,
            role = User.Role.MITRA_INDUSTRI,
            nimOrKtp = nik,
            prodiOrCompany = company,
            jabatan = jabatan,
            password = password,
            isActive = false
        )
        registeredUsers.removeAll { it.nimOrKtp == nik || it.email.equals(email, ignoreCase = true) }
        registeredUsers.add(user)
        storage.deleteUsersMatching(nik, email)
        storage.upsertUser(user)
        return user
    }

    fun createProposal(
        title: String,
        category: String,
        scheme: String,
        teamMembers: List<String>,
        advisor: String,
        background: String,
        solution: String,
        outcomes: List<String>,
        duration: String,
        externalPartner: String = CAMPUS_NAME
    ): Proposal {
        val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val newProposal = Proposal(
            id = "USL-PBL-${System.currentTimeMillis() % 100000}",
            title = title,
            category = category,
            scheme = scheme,
            studentNim = currentUser.nimOrKtp,
            studentName = currentUser.name,
            studyProgram = currentUser.prodiOrCompany,
            teamMembers = teamMembers,
            advisorName = advisor,
            problemBackground = background,
            solutionDescription = solution,
            expectedOutcomes = outcomes,
            duration = duration,
            externalPartner = externalPartner.ifBlank { CAMPUS_NAME },
            status = Proposal.Status.MENUNGGU_REVIEW,
            submittedAt = dateFormat.format(Date()),
            reviewNotes = "Proposal berhasil disubmit ke SIAP-PBL $CAMPUS_SHORT. Menunggu review kelayakan dari Jurusan dan Dosen Pembimbing.",
            timelineStep = 1,
            kanbanProgress = "Backlog (Menunggu Persetujuan)",
            logbookCount = 0
        )
        addProposal(newProposal)
        return newProposal
    }

    private fun isExternalPartner(partner: String): Boolean {
        val trimmed = partner.trim()
        if (trimmed.isEmpty()) return false
        return !trimmed.equals(CAMPUS_NAME, ignoreCase = true) &&
            !trimmed.contains("Politani", ignoreCase = true)
    }

    fun getTotalAcceptedProjectsCount(): Int =
        proposals.count { it.status == Proposal.Status.DISETUJUI }

    fun getTotalStudentParticipantsCount(): Int =
        registeredStudents.values
            .distinctBy { it.email.ifBlank { it.nim }.lowercase(Locale.getDefault()) }
            .size

    fun getTotalExternalProjectsCount(): Int =
        proposals.count { isExternalPartner(it.externalPartner) } +
            showcases.count { it.proposerType.equals("Eksternal", ignoreCase = true) }

    fun getTotalShowcasedCount(): Int = showcases.size
}
