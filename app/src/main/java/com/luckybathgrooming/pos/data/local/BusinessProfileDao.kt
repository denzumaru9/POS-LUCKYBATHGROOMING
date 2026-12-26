package com.luckybathgrooming.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE profileId = 1 LIMIT 1")
    fun observeProfile(): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE profileId = 1 LIMIT 1")
    suspend fun getProfile(): BusinessProfileEntity?

    @Query("SELECT COUNT(*) FROM staff_users WHERE userId = :userId AND active = 1 AND role = :role")
    suspend fun activeActorCount(userId: Long, role: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: BusinessProfileEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(event: AuditEventEntity): Long

    @Transaction
    suspend fun saveAuthorized(
        actorId: Long,
        actorRole: String,
        profile: BusinessProfileEntity,
        audit: AuditEventEntity
    ) {
        require(actorRole in setOf("ADMIN", "CREATOR")) { "Hanya Admin/Creator yang dapat mengubah profil usaha." }
        require(activeActorCount(actorId, actorRole) == 1) { "Sesi Admin/Creator tidak aktif." }
        require(profile.profileId == 1L && profile.updatedByUserId == actorId && profile.updatedAtEpochMillis >= 0L) {
            "Identitas atau waktu profil usaha tidak valid."
        }
        require(profile.businessName.isNotBlank() && profile.businessName.length <= 120) {
            "Nama usaha wajib diisi (maksimal 120 karakter)."
        }
        require(profile.address.length <= 300 && profile.phone.length <= 40 && profile.email.length <= 120 &&
            profile.bankAccount.length <= 160 && profile.receiptFooter.length <= 240) {
            "Data profil usaha melebihi batas panjang."
        }
        require(audit.actorUserId == actorId) { "Aktor audit tidak sesuai." }
        save(profile)
        insertAudit(audit.copy(
            subjectUserId = profile.profileId,
            details = "businessName=${profile.businessName}; phone=${profile.phone}; email=${profile.email}"
        ))
    }
}
