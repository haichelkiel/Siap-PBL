package com.example.aplikasiaplikasiusulanmahasiswav.data

import android.content.Context
import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.StudentRecord
import com.example.aplikasiaplikasiusulanmahasiswav.model.User

class AndroidPblStorage(context: Context) : PblStorage {

    private val dbHelper = SiapPblDatabaseHelper(context.applicationContext)
    private val sessionManager = SessionManager(context.applicationContext)

    override fun isSeeded(): Boolean = sessionManager.isSeeded()

    override fun markSeeded() = sessionManager.markSeeded()

    override fun getAllStudents(): List<StudentRecord> = dbHelper.getAllStudents()

    override fun upsertStudent(student: StudentRecord) = dbHelper.upsertStudent(student)

    override fun getAllUsers(): List<User> = dbHelper.getAllUsers()

    override fun upsertUser(user: User) = dbHelper.upsertUser(user)

    override fun deleteUsersMatching(nimOrKtp: String, email: String?) =
        dbHelper.deleteUsersMatching(nimOrKtp, email)

    override fun getAllProposals(): List<Proposal> = dbHelper.getAllProposals()

    override fun insertProposalAtTop(proposal: Proposal) = dbHelper.insertProposalAtTop(proposal)

    override fun insertSeedProposals(proposals: List<Proposal>) = dbHelper.insertSeedProposals(proposals)

    override fun updateProposal(proposal: Proposal): Boolean = dbHelper.updateProposal(proposal)

    override fun deleteProposal(proposalId: String): Boolean = dbHelper.deleteProposal(proposalId)

    override fun getAllShowcases(): List<PblShowcase> = dbHelper.getAllShowcases()

    override fun insertShowcases(showcases: List<PblShowcase>) = dbHelper.insertShowcases(showcases)

    override fun isLoggedIn(): Boolean = sessionManager.isLoggedIn()

    override fun getLoggedInUserId(): String? = sessionManager.getLoggedInUserId()

    override fun saveSession(isLoggedIn: Boolean, userId: String?) =
        sessionManager.saveSession(isLoggedIn, userId)
}
