package com.example.aplikasiaplikasiusulanmahasiswav.model

data class StudentRecord(
    val nim: String,
    val name: String,
    val studyProgram: String,
    val department: String,
    val email: String,
    val isActive: Boolean = true
)
