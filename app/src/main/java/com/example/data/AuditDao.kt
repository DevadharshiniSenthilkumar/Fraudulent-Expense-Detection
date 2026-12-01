package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditDao {

    @Query("SELECT * FROM claims ORDER BY riskScore DESC, createdAtMs DESC")
    fun observeAllClaims(): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims WHERE claimId = :claimId LIMIT 1")
    fun observeClaimById(claimId: String): Flow<ClaimEntity?>

    @Query("SELECT * FROM claims")
    suspend fun getAllClaimsOnce(): List<ClaimEntity>

    @Query("SELECT COUNT(*) FROM claims")
    suspend fun getClaimCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaims(claims: List<ClaimEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaim(claim: ClaimEntity)

    @Query(
        """
        UPDATE claims
        SET verdictName = :verdictName,
            auditorNote = :note,
            reviewedByRole = :role
        WHERE claimId = :claimId
        """
    )
    suspend fun updateVerdict(claimId: String, verdictName: String, note: String, role: String)

    @Query("SELECT * FROM audit_logs ORDER BY timestampMs DESC LIMIT 100")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM deliverables ORDER BY id ASC")
    fun observeDeliverables(): Flow<List<DeliverableEntity>>

    @Query("SELECT COUNT(*) FROM deliverables")
    suspend fun getDeliverableCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliverables(items: List<DeliverableEntity>)

    @Query("UPDATE deliverables SET isCompleted = :completed WHERE id = :id")
    suspend fun updateDeliverableStatus(id: Int, completed: Boolean)
}
