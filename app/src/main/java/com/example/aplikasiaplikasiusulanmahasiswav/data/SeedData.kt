package com.example.aplikasiaplikasiusulanmahasiswav.data

import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.StudentRecord
import com.example.aplikasiaplikasiusulanmahasiswav.model.User

/**
 * Initial seed data and static campus reference lists for SIAP-PBL.
 * Used only to populate local storage on first launch when the database has not been seeded yet.
 */
object SeedData {

    const val CAMPUS_NAME = "Politeknik Pertanian Negeri Samarinda"
    const val CAMPUS_SHORT = "Politani Samarinda"
    const val CAMPUS_DOMAIN = "politanisamarinda.ac.id"

    val advisorsList = listOf(
        "Dr. Ir. Hendra Kusuma, S.Kom., M.T.",
        "Dr. Ratna Sari Dewi, S.P., M.Si.",
        "Ir. Agus Salim, M.P. (Kehutanan)",
        "Fitriani, S.Kom., M.Cs.",
        "Bambang Hartono, S.T., M.Eng.",
        "Nurul Hidayah, S.Si., M.T. (Geomatika)"
    )

    val categoriesList = listOf(
        "Software Engineering & Agro-Web",
        "Mobile Application & Smart Farming",
        "IoT Pertanian & Greenhouse Pintar",
        "GIS, Geomatika & Pemetaan Lahan",
        "Teknologi Hasil Hutan & Rekayasa Kayu",
        "Pengolahan Pangan & Bioproses",
        "Pengelolaan Lingkungan & Konservasi",
        "Sistem Informasi Akuntansi & Agribisnis"
    )

    val durationsList = listOf(
        "1 Semester (Ganjil 2026/2027)",
        "1 Semester (Genap 2026/2027)",
        "2 Semester (Tahun Akademik 2026/2027)"
    )

    val departmentClusters = listOf(
        "Semua Jurusan",
        "Teknologi & Informatika",
        "Pertanian & Perkebunan",
        "Kehutanan & Lingkungan",
        "Geomatika & Pangan"
    )

    fun initialStudents(): List<StudentRecord> = listOf(
        StudentRecord(
            nim = "H231600101",
            name = "Ahmad Fauzi",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            department = "Teknologi & Informatika",
            email = "ahmad.fauzi@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "H231600142",
            name = "Siti Rahmawati",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            department = "Teknologi & Informatika",
            email = "siti.rahma@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "H231400015",
            name = "Budi Santoso",
            studyProgram = "D4 Pengelolaan Perkebunan",
            department = "Manajemen Pertanian",
            email = "budi.santoso@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "H231100088",
            name = "Dian Permata",
            studyProgram = "D3 Pengelolaan Hutan",
            department = "Kehutanan & Lingkungan",
            email = "dian.permata@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "H231500020",
            name = "Muhammad Rizky",
            studyProgram = "D4 Teknologi Rekayasa Geomatika dan Survei",
            department = "Geomatika & Lingkungan",
            email = "m.rizky@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "H231300033",
            name = "Nadia Putri",
            studyProgram = "D4 Teknologi Rekayasa Pangan",
            department = "Teknologi Pertanian",
            email = "nadia.putri@politanisamarinda.ac.id",
            isActive = false
        ),
        StudentRecord(
            nim = "2316001001",
            name = "Ahmad Fauzi",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            department = "Teknologi & Informatika",
            email = "ahmad.fauzi@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "2316001042",
            name = "Siti Rahmawati",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            department = "Teknologi & Informatika",
            email = "siti.rahma@politanisamarinda.ac.id",
            isActive = true
        ),
        StudentRecord(
            nim = "2314001015",
            name = "Budi Santoso",
            studyProgram = "D4 Pengelolaan Perkebunan",
            department = "Manajemen Pertanian",
            email = "budi.santoso@politanisamarinda.ac.id",
            isActive = true
        )
    )

    fun initialUsers(): List<User> = listOf(
        User(
            id = "USR-001",
            name = "Ahmad Fauzi",
            email = "ahmad.fauzi@politanisamarinda.ac.id",
            role = User.Role.MAHASISWA,
            nimOrKtp = "2316001001",
            prodiOrCompany = "D4 Teknologi Rekayasa Perangkat Lunak",
            jabatan = "Mahasiswa",
            password = "Pbl12345",
            isActive = true
        ),
        User(
            id = "DSN-001",
            name = "Dr. Ir. Hendra Kusuma, S.Kom., M.T.",
            email = "hendra.kusuma@politanisamarinda.ac.id",
            role = User.Role.DOSEN,
            nimOrKtp = "198204152010121001",
            prodiOrCompany = "Jurusan Teknologi & Informatika - Politani Samarinda",
            jabatan = "Dosen / Koordinator PBL",
            password = "Dosen123",
            isActive = true
        ),
        User(
            id = "MTR-001",
            name = "Ir. Wahyu Prasetyo",
            email = "wahyu.prasetyo@pupukkaltim.com",
            role = User.Role.MITRA_INDUSTRI,
            nimOrKtp = "6472011508850001",
            prodiOrCompany = "PT Pupuk Kalimantan Timur",
            jabatan = "Senior Agritech Engineer",
            password = "Mitra123",
            isActive = true
        )
    )

    fun initialProposals(): List<Proposal> = listOf(
        Proposal(
            id = "USL-PBL-2026-001",
            title = "Sistem Monitoring Kelembaban Tanah & Irigasi Otomatis Kebun Sawit Berbasis IoT",
            category = "IoT Pertanian & Greenhouse Pintar",
            scheme = "Kelompok",
            studentNim = "2316001001",
            studentName = "Ahmad Fauzi",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            teamMembers = listOf(
                "Ahmad Fauzi (2316001001)",
                "Siti Rahmawati (2316001042)",
                "Budi Santoso (2314001015)"
            ),
            advisorName = "Dr. Ir. Hendra Kusuma, S.Kom., M.T.",
            problemBackground = "Lahan praktik perkebunan di Samarinda Seberang sering mengalami fluktuasi kadar air tanah pada musim kemarau yang memengaruhi pertumbuhan bibit sawit dan kakao.",
            solutionDescription = "Membangun simpul sensor ESP32 + LoRaWAN untuk membaca kelembaban tanah, suhu, dan pH serta mengendalikan katup irigasi tetes otomatis melalui dashboard web & Android.",
            expectedOutcomes = listOf(
                "Prototype Node Sensor IoT Tahan Cuaca",
                "Dashboard Monitoring Web & Android",
                "Laporan Akhir PBL & Hak Cipta (HKI)"
            ),
            duration = "1 Semester (Ganjil 2026/2027)",
            externalPartner = "Kebun Percobaan Politani Samarinda",
            status = Proposal.Status.DISETUJUI,
            submittedAt = "10 Oktober 2026",
            reviewNotes = "Proposal sangat relevan dengan visi agro-industri Politeknik Pertanian Negeri Samarinda. Disetujui untuk tahap implementasi lapangan.",
            timelineStep = 4,
            kanbanProgress = "In Progress (3/4 Task Selesai)",
            logbookCount = 8
        ),
        Proposal(
            id = "USL-PBL-2026-002",
            title = "Pemetaan Tutupan Lahan & Deteksi Titik Rawan Kebakaran Hutan Menggunakan Drone GIS",
            category = "GIS, Geomatika & Pemetaan Lahan",
            scheme = "Kelompok",
            studentNim = "2316001001",
            studentName = "Ahmad Fauzi",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            teamMembers = listOf(
                "Ahmad Fauzi (2316001001)",
                "Muhammad Rizky (H231500020)",
                "Dian Permata (H231100088)"
            ),
            advisorName = "Nurul Hidayah, S.Si., M.T. (Geomatika)",
            problemBackground = "Pemantauan wilayah hutan pendidikan Politani Samarinda membutuhkan pembaruan peta spasial berkala untuk mitigasi risiko kebakaran lahan gambut dan mineral.",
            solutionDescription = "Mengintegrasikan citra ortofoto drone dengan pemrosesan indeks vegetasi (NDVI) dan peringatan dini hotspot ke dalam portal peta interaktif.",
            expectedOutcomes = listOf(
                "Peta Ortofoto & Layer NDVI Terkalibrasi",
                "Aplikasi WebGIS Pelaporan Titik Api",
                "Dokumen Teknis & Poster Pamer.in"
            ),
            duration = "1 Semester (Ganjil 2026/2027)",
            externalPartner = "BKSDA Kalimantan Timur",
            status = Proposal.Status.MENUNGGU_REVIEW,
            submittedAt = "14 Oktober 2026",
            reviewNotes = "Sedang dalam verifikasi izin terbang drone dan penjadwalan survei bersama Koordinator Prodi Geomatika & Kehutanan.",
            timelineStep = 2,
            kanbanProgress = "Backlog (1/4 Task Selesai)",
            logbookCount = 2
        ),
        Proposal(
            id = "USL-PBL-2026-003",
            title = "Aplikasi Marketplace Produk Olahan Pangan & Hasil Perkebunan Mitra Binaan Samarinda",
            category = "Software Engineering & Agro-Web",
            scheme = "Mandiri",
            studentNim = "2316001001",
            studentName = "Ahmad Fauzi",
            studyProgram = "D4 Teknologi Rekayasa Perangkat Lunak",
            teamMembers = listOf("Ahmad Fauzi (2316001001)"),
            advisorName = "Fitriani, S.Kom., M.Cs.",
            problemBackground = "Produk inovasi pangan mahasiswa (seperti olahan lada, jahe merah, dan madu kelulut) belum memiliki etalase digital terpadu bagi masyarakat Kalimantan Timur.",
            solutionDescription = "Mengembangkan platform katalog produk agribisnis berbasis mobile-web dengan fitur manajemen stok UKM, pelacakan batch produksi, dan integrasi QRIS.",
            expectedOutcomes = listOf(
                "Aplikasi Web & Mobile E-Agribisnis",
                "Laporan Akhir & Manual Pengguna"
            ),
            duration = "1 Semester (Ganjil 2026/2027)",
            externalPartner = "Koperasi Tani Mahakam Sejahtera",
            status = Proposal.Status.PERLU_REVISI,
            submittedAt = "08 Oktober 2026",
            reviewNotes = "Mohon lengkapi surat kesediaan mitra UKM binaan serta skema verifikasi izin P-IRT pada katalog produk.",
            timelineStep = 3,
            kanbanProgress = "Revisi Proposal (Menunggu Submit Ulang)",
            logbookCount = 1
        )
    )

    fun initialShowcases(): List<PblShowcase> = listOf(
        PblShowcase(
            id = "SHW-01",
            title = "Smart Greenhouse Hidroponik & Fertigasi Otomatis Berbasis ESP32",
            department = "Teknologi & Informatika",
            category = "IoT Pertanian & Greenhouse Pintar",
            subType = "Internet of Things",
            semester = "2025/2026 - Genap",
            teamCode = "PBL-TRPL-01",
            abstractText = "Otomatisasi pemantauan nutrisi (TDS), pH air, dan suhu udara rumah kaca berbasis mikrokontroler ESP32 dengan notifikasi real-time ke aplikasi Android.",
            team = "Tim AgroTech TRPL",
            teamMembers = listOf(
                "H231600101 — Ahmad Fauzi",
                "H231600142 — Siti Rahmawati",
                "H231400015 — Budi Santoso"
            ),
            advisor = "Dr. Ir. Hendra Kusuma, S.Kom., M.T.",
            proposerType = "Internal",
            externalPartner = "Politeknik Pertanian Negeri Samarinda",
            outcomes = listOf("Perangkat IoT Greenhouse", "Aplikasi Android", "Poster & Video Demo")
        ),
        PblShowcase(
            id = "SHW-02",
            title = "Sistem Traceability Rantai Pasok Tandan Buah Segar (TBS) Kelapa Sawit Kaltim",
            department = "Pertanian & Perkebunan",
            category = "Software Engineering & Agro-Web",
            subType = "Aplikasi Web",
            semester = "2025/2026 - Genap",
            teamCode = "PBL-BUN-04",
            abstractText = "Platform digital pencatatan panen, penimbangan, dan pelacakan asal blok kebun kelapa sawit terintegrasi QR Code untuk mendukung sertifikasi ISPO.",
            team = "Tim Sawit Digital",
            teamMembers = listOf(
                "H231400015 — Budi Santoso",
                "H231400091 — Rina Melati",
                "H231600118 — Yoga Pratama"
            ),
            advisor = "Dr. Ratna Sari Dewi, S.P., M.Si.",
            proposerType = "Eksternal",
            externalPartner = "Dinas Perkebunan Provinsi Kalimantan Timur",
            outcomes = listOf("Aplikasi Web Traceability", "QR Code Scanner", "Hak Cipta (HKI)")
        ),
        PblShowcase(
            id = "SHW-03",
            title = "WebGIS Inventarisasi Tegakan Hutan & Karbon Hutan Pendidikan Samarinda",
            department = "Kehutanan & Lingkungan",
            category = "GIS, Geomatika & Pemetaan Lahan",
            subType = "WebGIS & Survei",
            semester = "2025/2026 - Ganjil",
            teamCode = "PBL-HUT-02",
            abstractText = "Pemetaan digital potensi tegakan kayu, estimasi serapan karbon, dan pemantauan keanekaragaman hayati di kawasan hutan pendidikan Politani Samarinda.",
            team = "Tim Rimba Geomatika",
            teamMembers = listOf(
                "H231100088 — Dian Permata",
                "H231500020 — Muhammad Rizky"
            ),
            advisor = "Ir. Agus Salim, M.P. (Kehutanan)",
            proposerType = "Internal",
            externalPartner = "UPT Hutan Pendidikan Politani Samarinda",
            outcomes = listOf("Portal WebGIS", "Dataset Spasial QGIS", "Laporan Teknis")
        ),
        PblShowcase(
            id = "SHW-04",
            title = "AI Klasifikasi Penyakit Daun Tanaman Lada & Kakao Berbasis Kamera Smartphone",
            department = "Teknologi & Informatika",
            category = "Mobile Application & Smart Farming",
            subType = "Artificial Intelligence",
            semester = "2025/2026 - Genap",
            teamCode = "PBL-TRPL-07",
            abstractText = "Model Convolutional Neural Network (MobileNetV2) offline-first pada aplikasi Android untuk mendeteksi bercak daun dan busuk buah kakao di lapangan.",
            team = "Tim AgroVision AI",
            teamMembers = listOf(
                "H231600142 — Siti Rahmawati",
                "H231600155 — Bagas Saputra"
            ),
            advisor = "Fitriani, S.Kom., M.Cs.",
            proposerType = "Eksternal",
            externalPartner = "PT Pupuk Kalimantan Timur",
            outcomes = listOf("Model AI TFLite", "Aplikasi Android", "Video Presentasi")
        ),
        PblShowcase(
            id = "SHW-05",
            title = "Aplikasi Pengendalian Mutu Pengeringan & Uji Kekuatan Rekayasa Kayu Komposit",
            department = "Kehutanan & Lingkungan",
            category = "Teknologi Hasil Hutan & Rekayasa Kayu",
            subType = "Sistem Monitoring Lab",
            semester = "2024/2025 - Genap",
            teamCode = "PBL-THH-03",
            abstractText = "Sistem pencatatan digital kadar air kayu oven (kiln dry) serta perhitungan otomatis standar SNI kuat lentur dan kuat tekan papan komposit.",
            team = "Tim WoodTech Samarinda",
            teamMembers = listOf(
                "H231200044 — Fajar Nugroho",
                "H231200067 — Maya Anggraini"
            ),
            advisor = "Bambang Hartono, S.T., M.Eng.",
            proposerType = "Eksternal",
            externalPartner = "Asosiasi Industri Perkayuan Kaltim",
            outcomes = listOf("Aplikasi Lab Pengujian", "SOP Digital", "Poster Proyek")
        ),
        PblShowcase(
            id = "SHW-06",
            title = "Sistem Informasi Ketertelusuran Mutu Pengolahan Kopi Liberika & Madu Kelulut",
            department = "Geomatika & Pangan",
            category = "Pengolahan Pangan & Bioproses",
            subType = "Aplikasi Web & Mobile",
            semester = "2025/2026 - Ganjil",
            teamCode = "PBL-TRP-05",
            abstractText = "Digitalisasi proses pascapanen, kurva sangrai, kadar air madu kelulut, dan label QR ketertelusuran produk unggulan Kalimantan Timur.",
            team = "Tim Pangan Nusantara",
            teamMembers = listOf(
                "H231300033 — Nadia Putri",
                "H231300051 — Arif Rahman"
            ),
            advisor = "Dr. Ratna Sari Dewi, S.P., M.Si.",
            proposerType = "Internal",
            externalPartner = "Politeknik Pertanian Negeri Samarinda",
            outcomes = listOf("Aplikasi Web Mutu Pangan", "Label QR Produk", "Laporan Akhir")
        )
    )
}
