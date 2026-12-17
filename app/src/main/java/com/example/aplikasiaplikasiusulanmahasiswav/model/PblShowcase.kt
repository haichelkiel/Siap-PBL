package com.example.aplikasiaplikasiusulanmahasiswav.model

data class PblShowcase(
    val id: String,
    val title: String,
    val department: String,
    val category: String,
    val subType: String,
    val semester: String,
    val teamCode: String,
    val abstractText: String,
    val team: String,
    val teamMembers: List<String>,
    val advisor: String,
    val proposerType: String = "Internal", // "Internal" or "Eksternal"
    val externalPartner: String = "Politeknik Pertanian Negeri Samarinda",
    val demoVideoTitle: String = "Video Demo & Presentasi PBL",
    val outcomes: List<String> = listOf("Aplikasi / Sistem", "Poster Proyek", "Laporan Akhir")
)
