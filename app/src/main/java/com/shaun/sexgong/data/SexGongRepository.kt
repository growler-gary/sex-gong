package com.shaun.sexgong.data

import com.shaun.sexgong.Positions
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class MemberUi(val id: String, val name: String, val isYou: Boolean)
data class GongUi(
    val id: String,
    val createdAt: Long,
    val fromId: String,
    val fromName: String,
    val toIds: List<String>,
    val toNames: List<String>,
    val positionId: String,
    val positionLabel: String,
    val isSentByYou: Boolean,
    val isReceivedByYou: Boolean,
)

data class StatsUi(
    val sentThisWeek: Int,
    val receivedThisWeek: Int,
    val totalThisWeek: Int,
    val sentLastWeek: Int,
    val receivedLastWeek: Int,
    val totalLastWeek: Int,
    val sentWowPct: Int?,
    val receivedWowPct: Int?,
    val totalWowPct: Int?,
    val sentMonth: Int,
    val receivedMonth: Int,
    val totalAll: Int,
    val positionCounts: List<Pair<String, Int>>,
    val mostNotified: List<Pair<String, Int>>,
    val mostReceivedFrom: List<Pair<String, Int>>,
)

sealed class GongResult {
    data object Success : GongResult()
    data class Cooldown(val remainingMs: Long) : GongResult()
    data object NoTargets : GongResult()
    data object NotReady : GongResult()
}

class SexGongRepository(private val db: AppDatabase) {
    private val dao = db.dao()

    val state: Flow<AppStateEntity?> = dao.observeState()
    val profiles: Flow<List<ProfileEntity>> = dao.observeProfiles()

    fun members(circleId: String): Flow<List<MembershipEntity>> = dao.observeMembers(circleId)
    fun gongs(circleId: String): Flow<List<GongEntity>> = dao.observeGongs(circleId)

    fun gongsUi(circleId: String, activeProfileId: String?): Flow<List<GongUi>> =
        dao.observeGongs(circleId).map { list ->
            list.map { it.toUi(activeProfileId) }
        }

    suspend fun ensureState() {
        if (dao.getState() == null) {
            dao.upsertState(AppStateEntity())
        }
    }

    suspend fun bootstrapIfNeeded(): Boolean {
        ensureState()
        val state = dao.getState()!!
        return state.activeProfileId != null && state.activeCircleId != null
    }

    /**
     * Local demo onboarding: create you + optional partner + circle with 3-day invite.
     */
    suspend fun createCircleLocal(
        yourName: String,
        partnerName: String?,
        circleName: String = "The Circle",
    ): Pair<String, String> {
        ensureState()
        val youId = "p_" + UUID.randomUUID().toString().take(8)
        val circleId = "c_" + UUID.randomUUID().toString().take(8)
        val code = randomInviteCode()
        val expires = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3)

        dao.upsertProfile(ProfileEntity(youId, yourName.trim().ifBlank { "You" }, true))
        dao.upsertCircle(
            CircleEntity(
                id = circleId,
                name = circleName.trim().ifBlank { "The Circle" },
                inviteCode = code,
                inviteExpiresAt = expires,
            )
        )
        dao.upsertMembership(
            MembershipEntity(
                circleId = circleId,
                profileId = youId,
                displayNameFrozen = yourName.trim().ifBlank { "You" },
            )
        )

        val partnerId = if (!partnerName.isNullOrBlank()) {
            val id = "p_" + UUID.randomUUID().toString().take(8)
            dao.upsertProfile(ProfileEntity(id, partnerName.trim(), true))
            dao.upsertMembership(
                MembershipEntity(
                    circleId = circleId,
                    profileId = id,
                    displayNameFrozen = partnerName.trim(),
                )
            )
            id
        } else null

        val targets = partnerId ?: ""
        dao.upsertState(
            AppStateEntity(
                activeProfileId = youId,
                activeCircleId = circleId,
                lastTargetIdsCsv = targets,
                lastPositionId = "none",
            )
        )
        return circleId to code
    }

    suspend fun joinWithCode(code: String, yourName: String): Boolean {
        ensureState()
        val normalized = code.filter { it.isDigit() }.take(6)
        val circle = dao.getCircleByCode(normalized) ?: return false
        if (circle.inviteExpiresAt < System.currentTimeMillis()) return false

        val youId = "p_" + UUID.randomUUID().toString().take(8)
        val name = yourName.trim().ifBlank { "Friend" }
        dao.upsertProfile(ProfileEntity(youId, name, true))
        if (dao.getMembership(circle.id, youId) == null) {
            dao.upsertMembership(
                MembershipEntity(
                    circleId = circle.id,
                    profileId = youId,
                    displayNameFrozen = name,
                )
            )
        }
        dao.upsertState(
            (dao.getState() ?: AppStateEntity()).copy(
                activeProfileId = youId,
                activeCircleId = circle.id,
            )
        )
        return true
    }

    suspend fun addFriend(name: String) {
        val state = dao.getState() ?: return
        val circleId = state.activeCircleId ?: return
        val id = "p_" + UUID.randomUUID().toString().take(8)
        val n = name.trim().ifBlank { return }
        dao.upsertProfile(ProfileEntity(id, n, true))
        dao.upsertMembership(
            MembershipEntity(circleId = circleId, profileId = id, displayNameFrozen = n)
        )
    }

    suspend fun switchProfile(profileId: String) {
        val state = dao.getState() ?: return
        dao.upsertState(state.copy(activeProfileId = profileId))
    }

    suspend fun setTargets(ids: List<String>) {
        val state = dao.getState() ?: return
        dao.upsertState(state.copy(lastTargetIdsCsv = ids.joinToString(",")))
    }

    suspend fun setPosition(positionId: String) {
        val state = dao.getState() ?: return
        dao.upsertState(state.copy(lastPositionId = positionId))
    }

    suspend fun setFullScreen(enabled: Boolean) {
        val state = dao.getState() ?: return
        dao.upsertState(state.copy(fullScreenOnReceive = enabled))
    }

    suspend fun refreshInviteCode(): String? {
        val state = dao.getState() ?: return null
        val circleId = state.activeCircleId ?: return null
        val circle = dao.getCircle(circleId) ?: return null
        val code = randomInviteCode()
        val expires = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3)
        dao.upsertCircle(circle.copy(inviteCode = code, inviteExpiresAt = expires))
        return code
    }

    suspend fun sendGong(targetIds: List<String>, positionId: String): GongResult {
        val state = dao.getState() ?: return GongResult.NotReady
        val me = state.activeProfileId ?: return GongResult.NotReady
        val circleId = state.activeCircleId ?: return GongResult.NotReady
        if (targetIds.isEmpty()) return GongResult.NoTargets

        val now = System.currentTimeMillis()
        val remaining = state.lastGongAt + COOLDOWN_MS - now
        if (remaining > 0) return GongResult.Cooldown(remaining)

        val members = dao.getMembers(circleId).associateBy { it.profileId }
        val meMember = members[me] ?: return GongResult.NotReady
        val targets = targetIds.mapNotNull { members[it] }.filter { it.profileId != me }
        if (targets.isEmpty()) return GongResult.NoTargets

        val pos = Positions.byId(positionId)
        val gong = GongEntity(
            id = "g_" + UUID.randomUUID().toString().replace("-", "").take(12),
            circleId = circleId,
            fromId = me,
            fromName = meMember.displayNameFrozen,
            toIdsCsv = targets.joinToString(",") { it.profileId },
            toNamesCsv = targets.joinToString(",") { it.displayNameFrozen },
            positionId = pos.id,
            positionLabel = pos.label,
            createdAt = now,
        )
        dao.insertGong(gong)
        dao.upsertState(
            state.copy(
                lastGongAt = now,
                lastTargetIdsCsv = targets.joinToString(",") { it.profileId },
                lastPositionId = pos.id,
            )
        )
        return GongResult.Success
    }

    suspend fun clearHistory() {
        val state = dao.getState() ?: return
        val circleId = state.activeCircleId ?: return
        dao.clearGongs(circleId)
    }

    fun statsFlow(circleId: String, activeProfileId: String?): Flow<StatsUi> =
        dao.observeGongs(circleId).map { list -> computeStats(list, activeProfileId) }

    private fun computeStats(gongs: List<GongEntity>, me: String?): StatsUi {
        if (me == null) return emptyStats()
        val cal = Calendar.getInstance(Locale.getDefault())
        val thisWeekStart = startOfWeekSunday(cal.clone() as Calendar)
        val lastWeekStart = (thisWeekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
        val lastWeekEnd = thisWeekStart.timeInMillis
        val monthStart = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var sentW = 0
        var recvW = 0
        var sentLw = 0
        var recvLw = 0
        var sentM = 0
        var recvM = 0
        var sentAll = 0
        var recvAll = 0
        val pos = mutableMapOf<String, Int>()
        val notified = mutableMapOf<String, Int>()
        val from = mutableMapOf<String, Int>()

        for (g in gongs) {
            val sent = g.fromId == me
            val received = g.toIdsCsv.split(",").any { it == me }
            if (sent) sentAll++
            if (received) recvAll++
            if (g.createdAt >= thisWeekStart.timeInMillis) {
                if (sent) sentW++
                if (received) recvW++
            } else if (g.createdAt >= lastWeekStart.timeInMillis && g.createdAt < lastWeekEnd) {
                if (sent) sentLw++
                if (received) recvLw++
            }
            if (g.createdAt >= monthStart) {
                if (sent) sentM++
                if (received) recvM++
            }
            if (sent || received) {
                pos[g.positionLabel] = (pos[g.positionLabel] ?: 0) + 1
            }
            if (sent) {
                g.toNamesCsv.split(",").filter { it.isNotBlank() }.forEach { n ->
                    notified[n] = (notified[n] ?: 0) + 1
                }
            }
            if (received) {
                from[g.fromName] = (from[g.fromName] ?: 0) + 1
            }
        }

        fun wow(cur: Int, prev: Int): Int? =
            if (prev == 0) if (cur == 0) 0 else null else (((cur - prev).toDouble() / prev) * 100).roundToInt()

        return StatsUi(
            sentThisWeek = sentW,
            receivedThisWeek = recvW,
            totalThisWeek = sentW + recvW,
            sentLastWeek = sentLw,
            receivedLastWeek = recvLw,
            totalLastWeek = sentLw + recvLw,
            sentWowPct = wow(sentW, sentLw),
            receivedWowPct = wow(recvW, recvLw),
            totalWowPct = wow(sentW + recvW, sentLw + recvLw),
            sentMonth = sentM,
            receivedMonth = recvM,
            totalAll = sentAll + recvAll,
            positionCounts = pos.entries.sortedByDescending { it.value }.map { it.key to it.value },
            mostNotified = notified.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            mostReceivedFrom = from.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
        )
    }

    private fun emptyStats() = StatsUi(
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        emptyList(), emptyList(), emptyList(),
    )

    private fun startOfWeekSunday(cal: Calendar): Calendar {
        cal.firstDayOfWeek = Calendar.SUNDAY
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        cal.add(Calendar.DAY_OF_YEAR, -(dow - Calendar.SUNDAY))
        return cal
    }

    private fun GongEntity.toUi(me: String?) = GongUi(
        id = id,
        createdAt = createdAt,
        fromId = fromId,
        fromName = fromName,
        toIds = toIdsCsv.split(",").filter { it.isNotBlank() },
        toNames = toNamesCsv.split(",").filter { it.isNotBlank() },
        positionId = positionId,
        positionLabel = positionLabel,
        isSentByYou = fromId == me,
        isReceivedByYou = toIdsCsv.split(",").any { it == me },
    )

    private fun randomInviteCode(): String =
        (1..6).map { ('0'..'9').random() }.joinToString("")

    companion object {
        const val COOLDOWN_MS = 3 * 60 * 1000L
    }
}
