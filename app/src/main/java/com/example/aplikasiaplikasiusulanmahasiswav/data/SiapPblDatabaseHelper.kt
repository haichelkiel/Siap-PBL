package com.example.aplikasiaplikasiusulanmahasiswav.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.StudentRecord
import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import org.json.JSONArray

class SiapPblDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_STUDENTS (
                nim TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                study_program TEXT NOT NULL,
                department TEXT NOT NULL,
                email TEXT NOT NULL,
                is_active INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL,
                role TEXT NOT NULL,
                nim_or_ktp TEXT NOT NULL,
                prodi_or_company TEXT NOT NULL,
                jabatan TEXT NOT NULL,
                password TEXT NOT NULL,
                is_active INTEGER NOT NULL,
                photo_base64 TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_PROPOSALS (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                scheme TEXT NOT NULL,
                student_nim TEXT NOT NULL,
                student_name TEXT NOT NULL,
                study_program TEXT NOT NULL,
                team_members_json TEXT NOT NULL,
                advisor_name TEXT NOT NULL,
                problem_background TEXT NOT NULL,
                solution_description TEXT NOT NULL,
                expected_outcomes_json TEXT NOT NULL,
                duration TEXT NOT NULL,
                external_partner TEXT NOT NULL,
                status TEXT NOT NULL,
                submitted_at TEXT NOT NULL,
                review_notes TEXT NOT NULL,
                timeline_step INTEGER NOT NULL,
                kanban_progress TEXT NOT NULL,
                logbook_count INTEGER NOT NULL,
                sort_order INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SHOWCASES (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                department TEXT NOT NULL,
                category TEXT NOT NULL,
                sub_type TEXT NOT NULL,
                semester TEXT NOT NULL,
                team_code TEXT NOT NULL,
                abstract_text TEXT NOT NULL,
                team TEXT NOT NULL,
                team_members_json TEXT NOT NULL,
                advisor TEXT NOT NULL,
                proposer_type TEXT NOT NULL,
                external_partner TEXT NOT NULL,
                demo_video_title TEXT NOT NULL,
                outcomes_json TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN photo_base64 TEXT")
        }
    }

    fun getAllStudents(): List<StudentRecord> {
        val list = mutableListOf<StudentRecord>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_STUDENTS", null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    StudentRecord(
                        nim = cursor.getString(cursor.getColumnIndexOrThrow("nim")),
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        studyProgram = cursor.getString(cursor.getColumnIndexOrThrow("study_program")),
                        department = cursor.getString(cursor.getColumnIndexOrThrow("department")),
                        email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                        isActive = cursor.getInt(cursor.getColumnIndexOrThrow("is_active")) == 1
                    )
                )
            }
        }
        return list
    }

    fun upsertStudent(student: StudentRecord) {
        val values = ContentValues().apply {
            put("nim", student.nim)
            put("name", student.name)
            put("study_program", student.studyProgram)
            put("department", student.department)
            put("email", student.email)
            put("is_active", if (student.isActive) 1 else 0)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_STUDENTS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAllUsers(): List<User> {
        val list = mutableListOf<User>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_USERS", null).use { cursor ->
            while (cursor.moveToNext()) {
                val roleName = cursor.getString(cursor.getColumnIndexOrThrow("role"))
                val role = runCatching { User.Role.valueOf(roleName) }
                    .getOrDefault(User.Role.MAHASISWA)
                list.add(
                    User(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                        role = role,
                        nimOrKtp = cursor.getString(cursor.getColumnIndexOrThrow("nim_or_ktp")),
                        prodiOrCompany = cursor.getString(cursor.getColumnIndexOrThrow("prodi_or_company")),
                        jabatan = cursor.getString(cursor.getColumnIndexOrThrow("jabatan")),
                        password = cursor.getString(cursor.getColumnIndexOrThrow("password")),
                        isActive = cursor.getInt(cursor.getColumnIndexOrThrow("is_active")) == 1,
                        photoBase64 = cursor.getColumnIndex("photo_base64")
                            .takeIf { it >= 0 && !cursor.isNull(it) }
                            ?.let { cursor.getString(it) }
                    )
                )
            }
        }
        return list
    }

    fun upsertUser(user: User) {
        val values = ContentValues().apply {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
            put("role", user.role.name)
            put("nim_or_ktp", user.nimOrKtp)
            put("prodi_or_company", user.prodiOrCompany)
            put("jabatan", user.jabatan)
            put("password", user.password)
            put("is_active", if (user.isActive) 1 else 0)
            put("photo_base64", user.photoBase64)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_USERS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteUsersMatching(nimOrKtp: String, email: String?) {
        if (email.isNullOrBlank()) {
            writableDatabase.delete(
                TABLE_USERS,
                "LOWER(nim_or_ktp) = LOWER(?)",
                arrayOf(nimOrKtp)
            )
        } else {
            writableDatabase.delete(
                TABLE_USERS,
                "LOWER(nim_or_ktp) = LOWER(?) OR LOWER(email) = LOWER(?)",
                arrayOf(nimOrKtp, email)
            )
        }
    }

    fun getAllProposals(): List<Proposal> {
        val list = mutableListOf<Proposal>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_PROPOSALS ORDER BY sort_order DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val statusName = cursor.getString(cursor.getColumnIndexOrThrow("status"))
                val status = runCatching { Proposal.Status.valueOf(statusName) }
                    .getOrDefault(Proposal.Status.MENUNGGU_REVIEW)
                list.add(
                    Proposal(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
                        scheme = cursor.getString(cursor.getColumnIndexOrThrow("scheme")),
                        studentNim = cursor.getString(cursor.getColumnIndexOrThrow("student_nim")),
                        studentName = cursor.getString(cursor.getColumnIndexOrThrow("student_name")),
                        studyProgram = cursor.getString(cursor.getColumnIndexOrThrow("study_program")),
                        teamMembers = decodeStringList(
                            cursor.getString(cursor.getColumnIndexOrThrow("team_members_json"))
                        ),
                        advisorName = cursor.getString(cursor.getColumnIndexOrThrow("advisor_name")),
                        problemBackground = cursor.getString(cursor.getColumnIndexOrThrow("problem_background")),
                        solutionDescription = cursor.getString(cursor.getColumnIndexOrThrow("solution_description")),
                        expectedOutcomes = decodeStringList(
                            cursor.getString(cursor.getColumnIndexOrThrow("expected_outcomes_json"))
                        ),
                        duration = cursor.getString(cursor.getColumnIndexOrThrow("duration")),
                        externalPartner = cursor.getString(cursor.getColumnIndexOrThrow("external_partner")),
                        status = status,
                        submittedAt = cursor.getString(cursor.getColumnIndexOrThrow("submitted_at")),
                        reviewNotes = cursor.getString(cursor.getColumnIndexOrThrow("review_notes")),
                        timelineStep = cursor.getInt(cursor.getColumnIndexOrThrow("timeline_step")),
                        kanbanProgress = cursor.getString(cursor.getColumnIndexOrThrow("kanban_progress")),
                        logbookCount = cursor.getInt(cursor.getColumnIndexOrThrow("logbook_count"))
                    )
                )
            }
        }
        return list
    }

    fun insertProposalAtTop(proposal: Proposal) {
        val db = writableDatabase
        val nextSortOrder = getMaxSortOrder(db) + 1
        db.insertWithOnConflict(
            TABLE_PROPOSALS,
            null,
            proposalToValues(proposal, nextSortOrder),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun insertSeedProposals(proposals: List<Proposal>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val total = proposals.size
            proposals.forEachIndexed { index, proposal ->
                val sortOrder = (total - index).toLong()
                db.insertWithOnConflict(
                    TABLE_PROPOSALS,
                    null,
                    proposalToValues(proposal, sortOrder),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateProposal(proposal: Proposal): Boolean {
        val values = ContentValues().apply {
            put("title", proposal.title)
            put("category", proposal.category)
            put("scheme", proposal.scheme)
            put("student_nim", proposal.studentNim)
            put("student_name", proposal.studentName)
            put("study_program", proposal.studyProgram)
            put("team_members_json", encodeStringList(proposal.teamMembers))
            put("advisor_name", proposal.advisorName)
            put("problem_background", proposal.problemBackground)
            put("solution_description", proposal.solutionDescription)
            put("expected_outcomes_json", encodeStringList(proposal.expectedOutcomes))
            put("duration", proposal.duration)
            put("external_partner", proposal.externalPartner)
            put("status", proposal.status.name)
            put("submitted_at", proposal.submittedAt)
            put("review_notes", proposal.reviewNotes)
            put("timeline_step", proposal.timelineStep)
            put("kanban_progress", proposal.kanbanProgress)
            put("logbook_count", proposal.logbookCount)
        }
        val rows = writableDatabase.update(
            TABLE_PROPOSALS,
            values,
            "id = ?",
            arrayOf(proposal.id)
        )
        return rows > 0
    }

    fun deleteProposal(proposalId: String): Boolean {
        val rows = writableDatabase.delete(
            TABLE_PROPOSALS,
            "id = ?",
            arrayOf(proposalId)
        )
        return rows > 0
    }

    fun getAllShowcases(): List<PblShowcase> {
        val list = mutableListOf<PblShowcase>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_SHOWCASES ORDER BY id ASC", null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    PblShowcase(
                        id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                        department = cursor.getString(cursor.getColumnIndexOrThrow("department")),
                        category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
                        subType = cursor.getString(cursor.getColumnIndexOrThrow("sub_type")),
                        semester = cursor.getString(cursor.getColumnIndexOrThrow("semester")),
                        teamCode = cursor.getString(cursor.getColumnIndexOrThrow("team_code")),
                        abstractText = cursor.getString(cursor.getColumnIndexOrThrow("abstract_text")),
                        team = cursor.getString(cursor.getColumnIndexOrThrow("team")),
                        teamMembers = decodeStringList(
                            cursor.getString(cursor.getColumnIndexOrThrow("team_members_json"))
                        ),
                        advisor = cursor.getString(cursor.getColumnIndexOrThrow("advisor")),
                        proposerType = cursor.getString(cursor.getColumnIndexOrThrow("proposer_type")),
                        externalPartner = cursor.getString(cursor.getColumnIndexOrThrow("external_partner")),
                        demoVideoTitle = cursor.getString(cursor.getColumnIndexOrThrow("demo_video_title")),
                        outcomes = decodeStringList(
                            cursor.getString(cursor.getColumnIndexOrThrow("outcomes_json"))
                        )
                    )
                )
            }
        }
        return list
    }

    fun insertShowcases(showcases: List<PblShowcase>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in showcases) {
                val values = ContentValues().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("department", item.department)
                    put("category", item.category)
                    put("sub_type", item.subType)
                    put("semester", item.semester)
                    put("team_code", item.teamCode)
                    put("abstract_text", item.abstractText)
                    put("team", item.team)
                    put("team_members_json", encodeStringList(item.teamMembers))
                    put("advisor", item.advisor)
                    put("proposer_type", item.proposerType)
                    put("external_partner", item.externalPartner)
                    put("demo_video_title", item.demoVideoTitle)
                    put("outcomes_json", encodeStringList(item.outcomes))
                }
                db.insertWithOnConflict(
                    TABLE_SHOWCASES,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun getMaxSortOrder(db: SQLiteDatabase): Long {
        db.rawQuery("SELECT COALESCE(MAX(sort_order), 0) FROM $TABLE_PROPOSALS", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
    }

    private fun proposalToValues(proposal: Proposal, sortOrder: Long): ContentValues {
        return ContentValues().apply {
            put("id", proposal.id)
            put("title", proposal.title)
            put("category", proposal.category)
            put("scheme", proposal.scheme)
            put("student_nim", proposal.studentNim)
            put("student_name", proposal.studentName)
            put("study_program", proposal.studyProgram)
            put("team_members_json", encodeStringList(proposal.teamMembers))
            put("advisor_name", proposal.advisorName)
            put("problem_background", proposal.problemBackground)
            put("solution_description", proposal.solutionDescription)
            put("expected_outcomes_json", encodeStringList(proposal.expectedOutcomes))
            put("duration", proposal.duration)
            put("external_partner", proposal.externalPartner)
            put("status", proposal.status.name)
            put("submitted_at", proposal.submittedAt)
            put("review_notes", proposal.reviewNotes)
            put("timeline_step", proposal.timelineStep)
            put("kanban_progress", proposal.kanbanProgress)
            put("logbook_count", proposal.logbookCount)
            put("sort_order", sortOrder)
        }
    }

    private fun encodeStringList(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    private fun decodeStringList(json: String): List<String> {
        val result = mutableListOf<String>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            result.add(array.getString(i))
        }
        return result
    }

    companion object {
        private const val DATABASE_NAME = "siap_pbl.db"
        private const val DATABASE_VERSION = 2

        private const val TABLE_STUDENTS = "students"
        private const val TABLE_USERS = "users"
        private const val TABLE_PROPOSALS = "proposals"
        private const val TABLE_SHOWCASES = "showcases"
    }
}
