package com.example.aplikasiaplikasiusulanmahasiswav.model

data class Proposal(
    val id: String,
    val title: String,
    val category: String,
    val scheme: String, // "Mandiri" or "Kelompok"
    val studentNim: String,
    val studentName: String,
    val studyProgram: String,
    val teamMembers: List<String>,
    val advisorName: String,
    val problemBackground: String,
    val solutionDescription: String,
    val expectedOutcomes: List<String>,
    val duration: String, // e.g. "1 Semester (Ganjil 2026/2027)"
    val externalPartner: String = "Internal (Politani Samarinda)",
    val status: Status,
    val submittedAt: String,
    val reviewNotes: String = "",
    val timelineStep: Int = 1, // 1: Submitted, 2: Document Verification, 3: Academic Review, 4: Approved/Assigned
    val kanbanProgress: String = "Backlog (0/4 Task Selesai)",
    val logbookCount: Int = 0
) {
    enum class Status(val displayName: String) {
        MENUNGGU_REVIEW("Menunggu Review"),
        DISETUJUI("Disetujui"),
        PERLU_REVISI("Perlu Revisi"),
        DITOLAK("Ditolak")
    }
}
