package com.example.aplikasiaplikasiusulanmahasiswav.data

import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/** Login dan profil pengguna di Firebase. Password hanya dikirim ke Firebase Authentication. */
object FirebaseAccount {

    private val auth get() = FirebaseAuth.getInstance()
    private val users get() = FirebaseFirestore.getInstance().collection("users")

    val isSignedIn: Boolean get() = auth.currentUser != null

    fun register(user: User, password: String, onSuccess: (User) -> Unit, onError: (String) -> Unit) {
        auth.createUserWithEmailAndPassword(user.email, password)
            .addOnSuccessListener { result ->
                val account = result.user ?: return@addOnSuccessListener onError("Akun gagal dibuat.")
                val saved = user.copy(id = account.uid, email = account.email ?: user.email)
                val data = mapOf(
                    "name" to saved.name,
                    "email" to saved.email,
                    "role" to saved.role.name,
                    "nimOrKtp" to saved.nimOrKtp,
                    "prodiOrCompany" to saved.prodiOrCompany,
                    "jabatan" to saved.jabatan,
                    "isActive" to saved.isActive
                )
                users.document(account.uid).set(data)
                    .addOnSuccessListener {
                        if (!saved.isActive) auth.signOut()
                        onSuccess(saved)
                    }
                    .addOnFailureListener { error ->
                        // Hapus akun setengah jadi supaya email bisa didaftarkan ulang
                        account.delete()
                        onError("Profil gagal disimpan: ${error.localizedMessage}")
                    }
            }
            .addOnFailureListener { onError(it.localizedMessage ?: "Registrasi gagal.") }
    }

    fun login(email: String, password: String, onSuccess: (User) -> Unit, onError: (String) -> Unit) {
        fun fail(message: String) {
            auth.signOut()
            onError(message)
        }
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: return@addOnSuccessListener fail("Login gagal.")
                users.document(uid).get()
                    .addOnSuccessListener profile@{ doc ->
                        val role = User.Role.values().firstOrNull { it.name == doc.getString("role") }
                            ?: return@profile fail("Profil akun tidak ditemukan.")
                        if (doc.getBoolean("isActive") != true) {
                            return@profile fail("Akun masih menunggu aktivasi.")
                        }
                        onSuccess(
                            User(
                                id = uid,
                                name = doc.getString("name").orEmpty(),
                                email = doc.getString("email").orEmpty(),
                                role = role,
                                nimOrKtp = doc.getString("nimOrKtp").orEmpty(),
                                prodiOrCompany = doc.getString("prodiOrCompany").orEmpty(),
                                jabatan = doc.getString("jabatan").orEmpty(),
                                password = "",
                                photoBase64 = doc.getString("photoBase64")
                            )
                        )
                    }
                    .addOnFailureListener { fail("Profil gagal dibaca: ${it.localizedMessage}") }
            }
            .addOnFailureListener { onError("Email atau password salah, atau tidak ada koneksi.") }
    }

    /** Cari akun di Firestore berdasarkan NIM/NIK, lalu email. Hasil null = tidak ditemukan. */
    fun checkAccount(query: String, onResult: (User?) -> Unit, onError: (String) -> Unit) {
        val q = query.trim()
        fun toUser(doc: com.google.firebase.firestore.DocumentSnapshot) = User(
            id = doc.id,
            name = doc.getString("name").orEmpty(),
            email = doc.getString("email").orEmpty(),
            role = User.Role.values().firstOrNull { it.name == doc.getString("role") }
                ?: User.Role.MAHASISWA,
            nimOrKtp = doc.getString("nimOrKtp").orEmpty(),
            prodiOrCompany = doc.getString("prodiOrCompany").orEmpty(),
            jabatan = doc.getString("jabatan").orEmpty(),
            password = "",
            isActive = doc.getBoolean("isActive") == true,
            photoBase64 = doc.getString("photoBase64")
        )
        users.whereEqualTo("nimOrKtp", q.uppercase()).limit(1).get()
            .addOnSuccessListener { r ->
                val hit = r.documents.firstOrNull()
                if (hit != null) return@addOnSuccessListener onResult(toUser(hit))
                users.whereEqualTo("email", q).limit(1).get()
                    .addOnSuccessListener { r2 -> onResult(r2.documents.firstOrNull()?.let(::toUser)) }
                    .addOnFailureListener { onError(it.localizedMessage ?: "Gagal mencari") }
            }
            .addOnFailureListener { onError(it.localizedMessage ?: "Gagal mencari") }
    }

    fun resetPassword(email: String, onDone: (String) -> Unit) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { onDone("Jika $email terdaftar, tautan reset sudah dikirim. Cek juga folder spam.") }
            .addOnFailureListener { onDone("Gagal mengirim: ${it.localizedMessage}") }
    }

    fun changePassword(newPassword: String, onDone: (String) -> Unit) {
        val account = auth.currentUser ?: return onDone("Silakan login ulang.")
        account.updatePassword(newPassword)
            .addOnSuccessListener { onDone("Password berhasil diubah.") }
            .addOnFailureListener { onDone("Gagal: ${it.localizedMessage}. Coba logout lalu login lagi.") }
    }

    fun updatePhoto(base64: String, onDone: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid
            ?: return onDone(false, "Sesi login berakhir. Silakan login ulang.")
        users.document(uid)
            .update("photoBase64", base64)
            .addOnSuccessListener { onDone(true, null) }
            .addOnFailureListener { err ->
                onDone(false, err.localizedMessage ?: "Gagal mengunggah foto profil. Periksa koneksi internet.")
            }
    }

    fun removePhoto(onDone: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid
            ?: return onDone(false, "Sesi login berakhir. Silakan login ulang.")
        users.document(uid)
            .update("photoBase64", FieldValue.delete())
            .addOnSuccessListener { onDone(true, null) }
            .addOnFailureListener { err ->
                onDone(false, err.localizedMessage ?: "Gagal menghapus foto profil. Periksa koneksi internet.")
            }
    }

    fun syncCurrentUserPhoto(onResult: (String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        users.document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    onResult(doc.getString("photoBase64"))
                }
            }
    }

    fun logout() = auth.signOut()
}
