package com.example.aplikasiaplikasiusulanmahasiswav.data

import com.example.aplikasiaplikasiusulanmahasiswav.model.PblShowcase
import com.example.aplikasiaplikasiusulanmahasiswav.model.Proposal
import com.example.aplikasiaplikasiusulanmahasiswav.model.StudentRecord
import com.example.aplikasiaplikasiusulanmahasiswav.model.User

interface PblStorage {
    fun isSeeded(): Boolean
    fun markSeeded()

    fun getAllStudents(): List<StudentRecord>
    fun upsertStudent(student: StudentRecord)

    fun getAllUsers(): List<User>
    fun upsertUser(user: User)
    fun deleteUsersMatching(nimOrKtp: String, email: String?)

    fun getAllProposals(): List<Proposal>
    fun insertProposalAtTop(proposal: Proposal)
    fun insertSeedProposals(proposals: List<Proposal>)
    fun updateProposal(proposal: Proposal): Boolean
    fun deleteProposal(proposalId: String): Boolean

    fun getAllShowcases(): List<PblShowcase>
    fun insertShowcases(showcases: List<PblShowcase>)

    fun isLoggedIn(): Boolean
    fun getLoggedInUserId(): String?
    fun saveSession(isLoggedIn: Boolean, userId: String?)
}

class InMemoryPblStorage : PblStorage {
    private var seeded = false
    private val students = linkedMapOf<String, StudentRecord>()
    private val users = mutableListOf<User>()
    private val proposals = mutableListOf<Proposal>()
    private val showcases = mutableListOf<PblShowcase>()
    private var loggedIn = false
    private var loggedInUserId: String? = null

    override fun isSeeded(): Boolean = seeded
    override fun markSeeded() {
        seeded = true
    }

    override fun getAllStudents(): List<StudentRecord> = students.values.toList()
    override fun upsertStudent(student: StudentRecord) {
        students[student.nim] = student
    }

    override fun getAllUsers(): List<User> = users.toList()
    override fun upsertUser(user: User) {
        users.removeAll { it.id == user.id }
        users.add(user)
    }

    override fun deleteUsersMatching(nimOrKtp: String, email: String?) {
        users.removeAll { existing ->
            existing.nimOrKtp.equals(nimOrKtp, ignoreCase = true) ||
                (!email.isNullOrBlank() && existing.email.equals(email, ignoreCase = true))
        }
    }

    override fun getAllProposals(): List<Proposal> = proposals.toList()
    override fun insertProposalAtTop(proposal: Proposal) {
        proposals.removeAll { it.id == proposal.id }
        proposals.add(0, proposal)
    }

    override fun insertSeedProposals(proposals: List<Proposal>) {
        this.proposals.addAll(proposals)
    }

    override fun updateProposal(proposal: Proposal): Boolean {
        val idx = proposals.indexOfFirst { it.id == proposal.id }
        if (idx < 0) return false
        proposals[idx] = proposal
        return true
    }

    override fun deleteProposal(proposalId: String): Boolean {
        return proposals.removeAll { it.id == proposalId }
    }

    override fun getAllShowcases(): List<PblShowcase> = showcases.toList()
    override fun insertShowcases(showcases: List<PblShowcase>) {
        this.showcases.clear()
        this.showcases.addAll(showcases)
    }

    override fun isLoggedIn(): Boolean = loggedIn
    override fun getLoggedInUserId(): String? = loggedInUserId
    override fun saveSession(isLoggedIn: Boolean, userId: String?) {
        this.loggedIn = isLoggedIn
        this.loggedInUserId = if (isLoggedIn) userId else null
    }
}
