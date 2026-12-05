package com.shaun.sexgong.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SexGongDao {
    @Query("SELECT * FROM app_state WHERE key = 'solo' LIMIT 1")
    fun observeState(): Flow<AppStateEntity?>

    @Query("SELECT * FROM app_state WHERE key = 'solo' LIMIT 1")
    suspend fun getState(): AppStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: AppStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("SELECT * FROM profiles ORDER BY displayName")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCircle(circle: CircleEntity)

    @Query("SELECT * FROM circles WHERE id = :id LIMIT 1")
    suspend fun getCircle(id: String): CircleEntity?

    @Query("SELECT * FROM circles WHERE inviteCode = :code LIMIT 1")
    suspend fun getCircleByCode(code: String): CircleEntity?

    @Query("SELECT * FROM circles ORDER BY createdAt DESC")
    fun observeCircles(): Flow<List<CircleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembership(membership: MembershipEntity)

    @Query("SELECT * FROM memberships WHERE circleId = :circleId ORDER BY joinedAt")
    fun observeMembers(circleId: String): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE circleId = :circleId ORDER BY joinedAt")
    suspend fun getMembers(circleId: String): List<MembershipEntity>

    @Query("SELECT * FROM memberships WHERE circleId = :circleId AND profileId = :profileId LIMIT 1")
    suspend fun getMembership(circleId: String, profileId: String): MembershipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGong(gong: GongEntity)

    @Query("SELECT * FROM gongs WHERE circleId = :circleId ORDER BY createdAt DESC")
    fun observeGongs(circleId: String): Flow<List<GongEntity>>

    @Query("SELECT * FROM gongs WHERE circleId = :circleId ORDER BY createdAt DESC")
    suspend fun getGongs(circleId: String): List<GongEntity>

    @Query("DELETE FROM gongs WHERE circleId = :circleId")
    suspend fun clearGongs(circleId: String)
}
