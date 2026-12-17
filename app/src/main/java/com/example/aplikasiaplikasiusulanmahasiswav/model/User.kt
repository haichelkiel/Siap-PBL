package com.example.aplikasiaplikasiusulanmahasiswav.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val role: Role,
    val nimOrKtp: String,
    val prodiOrCompany: String,
    val jabatan: String,
    val password: String = "Pbl12345",
    val isActive: Boolean = true,
    val photoBase64: String? = null
) {
    enum class Role(val label: String) {
        MAHASISWA("Mahasiswa"),
        MITRA_INDUSTRI("Mitra Industri"),
        DOSEN("Dosen / Manpro"),
        PRAKTISI("Praktisi"),
        PMM("PMM")
    }
}
