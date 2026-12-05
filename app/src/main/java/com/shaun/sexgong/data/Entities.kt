package com.shaun.sexgong.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val isLocalDevice: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "circles")
data class CircleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val inviteCode: String,
    val inviteExpiresAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memberships")
data class MembershipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val circleId: String,
    val profileId: String,
    val displayNameFrozen: String,
    val joinedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "gongs")
data class GongEntity(
    @PrimaryKey val id: String,
    val circleId: String,
    val fromId: String,
    val fromName: String, // frozen at send
    val toIdsCsv: String,
    val toNamesCsv: String, // frozen at send
    val positionId: String,
    val positionLabel: String, // frozen
    val createdAt: Long,
)

@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey val key: String = "solo",
    val activeProfileId: String? = null,
    val activeCircleId: String? = null,
    val lastGongAt: Long = 0L,
    val lastTargetIdsCsv: String = "",
    val lastPositionId: String = "none",
    val fullScreenOnReceive: Boolean = true,
)
