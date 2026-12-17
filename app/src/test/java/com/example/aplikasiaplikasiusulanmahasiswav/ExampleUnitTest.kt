package com.example.aplikasiaplikasiusulanmahasiswav

import com.example.aplikasiaplikasiusulanmahasiswav.data.InMemoryPblStorage
import com.example.aplikasiaplikasiusulanmahasiswav.data.SampleDataRepository
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ExampleUnitTest {

    private lateinit var storage: InMemoryPblStorage

    @Before
    fun setUp() {
        storage = InMemoryPblStorage()
        SampleDataRepository.initWithStorage(storage)
    }

    @Test
    fun campusBranding_isPolitaniSamarinda() {
        assertEquals("Politeknik Pertanian Negeri Samarinda", SampleDataRepository.CAMPUS_NAME)
        assertTrue(SampleDataRepository.showcaseList.isNotEmpty())
        assertTrue(
            SampleDataRepository.registeredStudents.values.all {
                it.email.endsWith("@politanisamarinda.ac.id")
            }
        )
    }

    @Test
    fun passwordValidation_enforcesUpperLowerDigitAndLength() {
        assertFalse(SampleDataRepository.isValidPassword("Ab1"))
        assertFalse(SampleDataRepository.isValidPassword("abcdefgh"))
        assertFalse(SampleDataRepository.isValidPassword("ABCDEFG1"))
        assertFalse(SampleDataRepository.isValidPassword("Abcdefgh"))
        assertTrue(SampleDataRepository.isValidPassword("Politani2026"))
    }

    @Test
    fun emailValidation_checksFormat() {
        assertTrue(SampleDataRepository.isValidEmail("mhs@politanisamarinda.ac.id"))
        assertFalse(SampleDataRepository.isValidEmail("invalid-email"))
        assertFalse(SampleDataRepository.isValidEmail("a b@domain.com"))
    }

    @Test
    fun authenticate_handlesInvalidRoleAndValidCredentials() {
        val noRole = SampleDataRepository.authenticate(0, "2316001001", "Pbl12345")
        assertTrue(noRole is SampleDataRepository.AuthResult.Error)

        val validStudent = SampleDataRepository.authenticate(1, "2316001001", "Pbl12345")
        assertTrue(validStudent is SampleDataRepository.AuthResult.Success)
        assertEquals("Ahmad Fauzi", (validStudent as SampleDataRepository.AuthResult.Success).user.name)

        val wrongPass = SampleDataRepository.authenticate(1, "2316001001", "wrong")
        assertTrue(wrongPass is SampleDataRepository.AuthResult.Error)
    }

    @Test
    fun checkAccountStatus_detectsPendingAndMissingAccounts() {
        val pendingStudent = SampleDataRepository.checkAccountStatus("Internal", "H231300033")
        assertTrue(pendingStudent.found)
        assertFalse(pendingStudent.isActive)

        val unknownUser = SampleDataRepository.checkAccountStatus("Eksternal", "9999999999")
        assertFalse(unknownUser.found)
    }

    @Test
    fun homeAndShowcaseStatistics_reflectRealDataWithoutHardcodedOffsets() {
        // Seed data: 1 approved proposal, 6 unique students, 2 external proposals + 3 external showcases = 5, 6 showcases
        assertEquals(1, SampleDataRepository.getTotalAcceptedProjectsCount())
        assertEquals(6, SampleDataRepository.getTotalStudentParticipantsCount())
        assertEquals(5, SampleDataRepository.getTotalExternalProjectsCount())
        assertEquals(6, SampleDataRepository.getTotalShowcasedCount())

        // Register a new student -> student participant count increases by 1
        SampleDataRepository.registerStudent(
            nim = "H231600999",
            name = "Rizka Amelia",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            email = "rizka.amelia@politanisamarinda.ac.id",
            password = "Password1"
        )
        assertEquals(7, SampleDataRepository.getTotalStudentParticipantsCount())

        // Create and approve an external proposal -> external & accepted counts increase
        val created = SampleDataRepository.createProposal(
            title = "Sistem Irigasi Hidroponik Mitra",
            category = "IoT Pertanian & Greenhouse Pintar",
            scheme = "Kelompok",
            teamMembers = listOf("Rizka Amelia (H231600999)"),
            advisor = SampleDataRepository.advisorsList.first(),
            background = "Irigasi manual kurang efisien.",
            solution = "Sensor otomatis.",
            outcomes = listOf("Prototype IoT"),
            duration = SampleDataRepository.durationsList.first(),
            externalPartner = "PT Kaltim Prima Agro"
        )
        assertEquals(6, SampleDataRepository.getTotalExternalProjectsCount())
        assertEquals(1, SampleDataRepository.getTotalAcceptedProjectsCount())

        SampleDataRepository.reviewProposal(created.id, Proposal.Status.DISETUJUI, "Layak")
        assertEquals(2, SampleDataRepository.getTotalAcceptedProjectsCount())
    }

    @Test
    fun persistenceAndSession_surviveAppRestartAndClearOnLogout() {
        // Login as Dosen
        val loginResult = SampleDataRepository.authenticate(
            1,
            "hendra.kusuma@politanisamarinda.ac.id",
            "Dosen123"
        )
        assertTrue(loginResult is SampleDataRepository.AuthResult.Success)
        assertTrue(SampleDataRepository.isLoggedIn)

        // Create a proposal and delete a seeded proposal
        val created = SampleDataRepository.createProposal(
            title = "Monitoring Sawit Pintar",
            category = "IoT Pertanian & Greenhouse Pintar",
            scheme = "Mandiri",
            teamMembers = listOf("Dr. Ir. Hendra Kusuma, S.Kom., M.T."),
            advisor = SampleDataRepository.advisorsList.first(),
            background = "Pemantauan lahan.",
            solution = "Sensor kelembaban.",
            outcomes = listOf("Aplikasi"),
            duration = SampleDataRepository.durationsList.first()
        )
        SampleDataRepository.deleteProposal("USL-PBL-2026-003")

        // Simulate app restart using the same persistent storage
        SampleDataRepository.initWithStorage(storage)

        // Session is restored without re-login
        assertTrue(SampleDataRepository.isLoggedIn)
        assertEquals(User.Role.DOSEN, SampleDataRepository.currentUser.role)

        // Created proposal persists and deleted seed proposal does not reappear
        val proposalsAfterRestart = SampleDataRepository.getProposals()
        assertTrue(proposalsAfterRestart.any { it.id == created.id })
        assertFalse(proposalsAfterRestart.any { it.id == "USL-PBL-2026-003" })

        // Logout clears saved session across restart
        SampleDataRepository.logout()
        SampleDataRepository.initWithStorage(storage)
        assertFalse(SampleDataRepository.isLoggedIn)
    }
}
