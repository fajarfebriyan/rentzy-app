package com.rentzy.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.rentzy.database.entity.TenantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TenantDao {

    @Upsert
    suspend fun upsert(tenant: TenantEntity): Long

    @Delete
    suspend fun delete(tenant: TenantEntity)

    @Query("SELECT * FROM tenants ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TenantEntity>>

    @Query("SELECT * FROM tenants WHERE name LIKE '%' || :query || '%' ORDER BY name COLLATE NOCASE ASC")
    fun search(query: String): Flow<List<TenantEntity>>

    @Query("SELECT * FROM tenants WHERE id = :id")
    suspend fun getById(id: Long): TenantEntity?

    @Query("DELETE FROM tenants")
    suspend fun deleteAll()

    // Keep this SELECT/JOIN body in sync with getTenantDetailRow below — only the WHERE
    // clause and Flow-vs-suspend return type differ. Room can't share a query fragment
    // between @Query methods, so both copies must be edited together.
    @Query(
        """
        SELECT t.id AS tenantId, t.name AS name, t.phone AS phone,
               u.label AS unitLabel, p.name AS propertyName,
               (SELECT b.status FROM bills b WHERE b.leaseId = l.id AND b.voided = 0
                ORDER BY b.periodStart DESC LIMIT 1) AS latestBillStatus
        FROM tenants t
        LEFT JOIN leases l ON l.tenantId = t.id AND l.status = 'ACTIVE'
        LEFT JOIN units u ON l.unitId = u.id
        LEFT JOIN properties p ON u.propertyId = p.id
        WHERE t.name LIKE '%' || :query || '%' OR t.phone LIKE '%' || :query || '%'
        ORDER BY t.name COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun observeTenantListRows(query: String, limit: Int): Flow<List<TenantListRow>>

    // Keep this SELECT/JOIN body in sync with observeTenantListRows above — only the WHERE
    // clause and Flow-vs-suspend return type differ. Room can't share a query fragment
    // between @Query methods, so both copies must be edited together.
    @Query(
        """
        SELECT t.id AS tenantId, t.name AS name, t.phone AS phone,
               u.label AS unitLabel, p.name AS propertyName,
               (SELECT b.status FROM bills b WHERE b.leaseId = l.id AND b.voided = 0
                ORDER BY b.periodStart DESC LIMIT 1) AS latestBillStatus
        FROM tenants t
        LEFT JOIN leases l ON l.tenantId = t.id AND l.status = 'ACTIVE'
        LEFT JOIN units u ON l.unitId = u.id
        LEFT JOIN properties p ON u.propertyId = p.id
        WHERE t.id = :id
        """,
    )
    suspend fun getTenantDetailRow(id: Long): TenantListRow?
}
