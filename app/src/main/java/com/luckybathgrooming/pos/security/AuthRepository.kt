package com.luckybathgrooming.pos.security

import android.util.Base64
import com.luckybathgrooming.pos.BuildConfig
import com.luckybathgrooming.pos.data.local.AuditEventDao
import com.luckybathgrooming.pos.data.local.AuditEventEntity
import com.luckybathgrooming.pos.data.local.StaffUserDao
import com.luckybathgrooming.pos.data.local.StaffUserEntity
import com.luckybathgrooming.pos.data.local.PosDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class StaffRole { CREATOR, ADMIN, KASIR, KARYAWAN }

data class AuthenticatedUser(
    val userId: Long,
    val displayName: String,
    val username: String,
    val role: StaffRole
)

data class StaffAccountSummary(
    val userId: Long,
    val displayName: String,
    val username: String,
    val role: StaffRole,
    val active: Boolean
)

sealed interface LoginResult {
    data class Success(val user: AuthenticatedUser) : LoginResult
    data class Rejected(val message: String) : LoginResult
    data class Locked(val untilEpochMillis: Long) : LoginResult
}

class AuthRepository(
    private val dao: StaffUserDao,
    private val auditDao: AuditEventDao,
    private val database: PosDatabase
) {
    // A session is trusted only when the exact object issued by a successful login is supplied.
    // A copied/reconstructed AuthenticatedUser with matching public fields is not a session.
    @Volatile private var activeSession: AuthenticatedUser? = null

    fun isCurrentSession(actor: AuthenticatedUser): Boolean = activeSession === actor

    fun logout() {
        activeSession = null
    }

    private suspend fun recordAudit(
        type: String,
        now: Long,
        actorId: Long? = null,
        subjectId: Long? = null,
        details: String = ""
    ) {
        auditDao.insert(AuditEventEntity(
            actorUserId = actorId,
            subjectUserId = subjectId,
            eventType = type,
            details = details.take(240),
            occurredAtEpochMillis = now
        ))
    }
    suspend fun hasAnyUser(): Boolean = dao.countUsers() > 0

    suspend fun listStaff(actor: AuthenticatedUser): List<StaffAccountSummary> {
        requireManager(actor)
        return dao.getAll().mapNotNull { user ->
            val role = runCatching { StaffRole.valueOf(user.role) }.getOrNull() ?: return@mapNotNull null
            StaffAccountSummary(user.userId, user.displayName, user.username, role, user.active)
        }
    }

    /** Debug-only account bootstrap. Caller must guard with BuildConfig.DEBUG. */
    suspend fun ensureDebugCreatorAccount(now: Long): Long {
        val creatorUsername = BuildConfig.CREATOR_USERNAME
        val creatorPassword = BuildConfig.CREATOR_PASSWORD
        if (creatorUsername.isBlank() && creatorPassword.isBlank()) return 0L
        require(creatorUsername.isNotBlank() && creatorPassword.isNotBlank()) {
            "Konfigurasi Creator debug tidak lengkap. Isi kedua nilai pada creator.local.properties atau environment."
        }
        val password = creatorPassword.toCharArray()
        return try {
            database.withTransaction {
                dao.findByUsername(creatorUsername)?.let { return@withTransaction it.userId }
                val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
                val creatorId = dao.insert(
                    StaffUserEntity(
                        displayName = "Creator",
                        username = creatorUsername,
                        role = StaffRole.CREATOR.name,
                        passwordSalt = Base64.encodeToString(salt, Base64.NO_WRAP),
                        passwordHash = Base64.encodeToString(derive(password, salt), Base64.NO_WRAP),
                        createdAtEpochMillis = now,
                        updatedAtEpochMillis = now
                    )
                )
                recordAudit("DEBUG_CREATOR_BOOTSTRAPPED", now, subjectId = creatorId, details = "Debug Creator account provisioned")
                creatorId
            }
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun createFirstAdmin(
        displayName: String,
        username: String,
        password: CharArray,
        now: Long
    ): Long = database.withTransaction {
        require(dao.countUsers() == 0) { "Admin awal sudah dibuat." }
        val id = createUserInternal(displayName, username, password, StaffRole.ADMIN, now)
        recordAudit("FIRST_ADMIN_CREATED", now, subjectId = id, details = "Initial administrator created")
        id
    }

    suspend fun createStaff(
        actor: AuthenticatedUser,
        displayName: String,
        username: String,
        password: CharArray,
        role: StaffRole,
        now: Long
    ): Long = database.withTransaction {
        requireManager(actor)
        val actorRole = StaffRole.valueOf(dao.findById(actor.userId)!!.role)
        require(role == StaffRole.KASIR || role == StaffRole.KARYAWAN) { "Akun Admin/Creator hanya dapat dibuat melalui prosedur khusus." }
        if (actorRole == StaffRole.ADMIN) require(role == StaffRole.KASIR || role == StaffRole.KARYAWAN)
        val id = createUserInternal(displayName, username, password, role, now)
        recordAudit("STAFF_ACCOUNT_CREATED", now, actor.userId, id, "role=${role.name}")
        id
    }

    private suspend fun createUserInternal(
        displayName: String,
        username: String,
        password: CharArray,
        role: StaffRole,
        now: Long
    ): Long {
        // Clear caller-owned password input even when validation, duplicate lookup,
        // PBKDF2 derivation, or the database insert fails.
        try {
            require(displayName.isNotBlank()) { "Nama petugas wajib diisi." }
            val normalizedUsername = username.trim().lowercase()
            require(normalizedUsername.matches(Regex("[a-z0-9._-]{3,32}"))) {
                "Username 3-32 karakter: huruf kecil, angka, titik, garis bawah, atau strip."
            }
            require(password.size >= 10) { "Kata sandi minimal 10 karakter." }
            require(password.any { it.isLetter() } && password.any { it.isDigit() }) {
                "Kata sandi harus memuat huruf dan angka."
            }
            require(dao.findByUsername(normalizedUsername) == null) { "Username sudah digunakan." }
            val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
            val hash = derive(password, salt)
            return dao.insert(
                StaffUserEntity(
                    displayName = displayName.trim(),
                    username = normalizedUsername,
                    role = role.name,
                    passwordSalt = Base64.encodeToString(salt, Base64.NO_WRAP),
                    passwordHash = Base64.encodeToString(hash, Base64.NO_WRAP),
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now
                )
            )
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun login(username: String, password: CharArray, now: Long): LoginResult {
        try {
            activeSession = null
            val outcome = database.withTransaction {
                val user = dao.findByUsername(username.trim().lowercase())
                    ?: run {
                        password.fill('\u0000')
                        recordAudit("LOGIN_FAILED_UNKNOWN_USERNAME", now, details = "Unknown username login attempt")
                        return@withTransaction LoginResult.Rejected("Username atau kata sandi salah.")
                    }
                if (!user.active) {
                    password.fill('\u0000')
                    recordAudit("LOGIN_REJECTED_INACTIVE", now, subjectId = user.userId)
                    return@withTransaction LoginResult.Rejected("Akun dinonaktifkan. Hubungi Admin.")
                }
                if (user.lockedUntilEpochMillis > now) {
                    password.fill('\u0000')
                    recordAudit("LOGIN_BLOCKED_LOCKOUT", now, subjectId = user.userId)
                    return@withTransaction LoginResult.Locked(user.lockedUntilEpochMillis)
                }
                val matches = try {
                    val salt = Base64.decode(user.passwordSalt, Base64.NO_WRAP)
                    val expected = Base64.decode(user.passwordHash, Base64.NO_WRAP)
                    MessageDigest.isEqual(expected, derive(password, salt))
                } finally {
                    password.fill('\u0000')
                }
                if (!matches) {
                    val attempts = user.failedAttempts + 1
                    val lockedUntil = if (attempts >= MAX_FAILURES) now + LOCK_DURATION_MS else 0L
                    dao.updateLoginFailure(user.userId, if (lockedUntil > 0) 0 else attempts, lockedUntil, now)
                    recordAudit(
                        if (lockedUntil > 0) "LOGIN_LOCKOUT_TRIGGERED" else "LOGIN_FAILED",
                        now,
                        subjectId = user.userId,
                        details = "attempt=$attempts"
                    )
                    return@withTransaction if (lockedUntil > 0) LoginResult.Locked(lockedUntil)
                    else LoginResult.Rejected("Username atau kata sandi salah.")
                }
                val role = runCatching { StaffRole.valueOf(user.role) }.getOrNull()
                    ?: run {
                        recordAudit("LOGIN_REJECTED_INVALID_ROLE", now, subjectId = user.userId)
                        return@withTransaction LoginResult.Rejected("Role akun tidak valid. Hubungi Admin.")
                    }
                dao.resetLoginFailures(user.userId, now)
                recordAudit("LOGIN_SUCCESS", now, actorId = user.userId, subjectId = user.userId)
                LoginResult.Success(AuthenticatedUser(user.userId, user.displayName, user.username, role))
            }
            if (outcome is LoginResult.Success) activeSession = outcome.user
            return outcome
        } finally {
            // Ensure the caller-owned password is cleared on every exit, including DB/audit errors.
            password.fill('\u0000')
        }
    }

    suspend fun setUserActive(actor: AuthenticatedUser, userId: Long, active: Boolean, now: Long) {
        database.withTransaction {
            requireManager(actor)
            val actorRole = StaffRole.valueOf(dao.findById(actor.userId)!!.role)
            val user = dao.findById(userId) ?: throw IllegalArgumentException("Akun tidak ditemukan.")
            val role = runCatching { StaffRole.valueOf(user.role) }.getOrNull()
                ?: throw IllegalArgumentException("Role akun tidak valid.")
            require(role != StaffRole.CREATOR) { "Akun Creator khusus tidak dapat dinonaktifkan." }
            if (actorRole == StaffRole.ADMIN) require(role == StaffRole.KASIR || role == StaffRole.KARYAWAN) { "Admin hanya dapat mengelola akun Kasir/Karyawan." }
            if (!active && role == StaffRole.ADMIN) {
                require(dao.countActiveAdmins() > 1) { "Admin aktif terakhir tidak dapat dinonaktifkan." }
            }
            dao.setActive(userId, active, now)
            recordAudit(if (active) "STAFF_ACCOUNT_ACTIVATED" else "STAFF_ACCOUNT_DEACTIVATED", now, actor.userId, userId, "role=${role.name}")
        }
        if (!active && userId == actor.userId) activeSession = null
    }

    private suspend fun requireManager(actor: AuthenticatedUser) {
        val stored = dao.findById(actor.userId) ?: throw IllegalArgumentException("Akun pengelola tidak ditemukan.")
        val storedRole = runCatching { StaffRole.valueOf(stored.role) }.getOrNull()
        require(isCurrentSession(actor) && stored.active && storedRole == actor.role && (storedRole == StaffRole.ADMIN || storedRole == StaffRole.CREATOR)) {
            "Akses pengelolaan akun ditolak."
        }
    }

    /** Re-authenticates an active manager for restore and other destructive local operations. */
    suspend fun verifyManagerPassword(
        actor: AuthenticatedUser,
        password: CharArray,
        now: Long
    ) {
        try {
            require(now >= 0L) { "Waktu autentikasi ulang tidak valid." }
            val verified = database.withTransaction {
                val user = dao.findById(actor.userId) ?: return@withTransaction false
                val role = runCatching { StaffRole.valueOf(user.role) }.getOrNull()
                if (!isCurrentSession(actor) || !user.active || role != actor.role ||
                    role !in setOf(StaffRole.ADMIN, StaffRole.CREATOR)
                ) return@withTransaction false
                val salt = Base64.decode(user.passwordSalt, Base64.NO_WRAP)
                val expected = Base64.decode(user.passwordHash, Base64.NO_WRAP)
                MessageDigest.isEqual(expected, derive(password, salt))
            }
            if (!verified) {
                recordAudit("SENSITIVE_ACTION_REAUTH_FAILED", now, actorId = actor.userId, subjectId = actor.userId)
                throw IllegalArgumentException("Autentikasi ulang gagal. Periksa kata sandi dan sesi Admin.")
            }
            recordAudit("SENSITIVE_ACTION_REAUTHENTICATED", now, actorId = actor.userId, subjectId = actor.userId)
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun changePassword(
        actor: AuthenticatedUser,
        targetUserId: Long,
        currentPassword: CharArray,
        newPassword: CharArray,
        now: Long
    ) {
        try {
            database.withTransaction {
                val actorRecord = dao.findById(actor.userId)
                    ?: throw IllegalArgumentException("Akun yang melakukan perubahan tidak ditemukan.")
                require(isCurrentSession(actor) && actorRecord.active && runCatching { StaffRole.valueOf(actorRecord.role) }.getOrNull() == actor.role) {
                    "Sesi akun tidak valid atau sudah dinonaktifkan."
                }
                val target = dao.findById(targetUserId)
                    ?: throw IllegalArgumentException("Akun tujuan tidak ditemukan.")
                val targetRole = runCatching { StaffRole.valueOf(target.role) }.getOrNull()
                    ?: throw IllegalArgumentException("Role akun tujuan tidak valid.")
                if (actor.userId != targetUserId) {
                    require(actor.role == StaffRole.CREATOR || actor.role == StaffRole.ADMIN) {
                        "Hanya Admin/Creator yang dapat mengubah kata sandi akun lain."
                    }
                    require(!(actor.role == StaffRole.ADMIN && targetRole == StaffRole.CREATOR)) {
                        "Admin tidak dapat mengubah kata sandi Creator."
                    }
                }
                val salt = Base64.decode(actorRecord.passwordSalt, Base64.NO_WRAP)
                val expected = Base64.decode(actorRecord.passwordHash, Base64.NO_WRAP)
                val authenticated = MessageDigest.isEqual(expected, derive(currentPassword, salt))
                require(authenticated) { "Kata sandi saat ini salah; perubahan dibatalkan." }
                require(newPassword.size >= 10 && newPassword.any(Char::isLetter) && newPassword.any(Char::isDigit)) {
                    "Kata sandi minimal 10 karakter dan harus memuat huruf serta angka."
                }
                val newSalt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
                dao.updatePassword(
                    targetUserId,
                    Base64.encodeToString(newSalt, Base64.NO_WRAP),
                    Base64.encodeToString(derive(newPassword, newSalt), Base64.NO_WRAP),
                    now
                )
                recordAudit("PASSWORD_CHANGED", now, actor.userId, targetUserId)
            }
            if (actor.userId == targetUserId) activeSession = null
        } finally {
            currentPassword.fill('\u0000')
            newPassword.fill('\u0000')
        }
    }

    private suspend fun derive(password: CharArray, salt: ByteArray): ByteArray =
        withContext(Dispatchers.Default) {
            val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, HASH_BITS)
            try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }

    companion object {
        private const val SALT_BYTES = 16
        private const val HASH_BITS = 256
        private const val PBKDF2_ITERATIONS = 210_000
        private const val MAX_FAILURES = 3
        private const val LOCK_DURATION_MS = 5 * 60 * 1000L
    }
}
