package com.shaun.sexgong.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shaun.sexgong.GongPlayer
import com.shaun.sexgong.NotificationHelper
import com.shaun.sexgong.Positions
import com.shaun.sexgong.SexGongApp
import com.shaun.sexgong.data.AppDatabase
import com.shaun.sexgong.data.AppStateEntity
import com.shaun.sexgong.data.CircleEntity
import com.shaun.sexgong.data.GongResult
import com.shaun.sexgong.data.GongUi
import com.shaun.sexgong.data.MembershipEntity
import com.shaun.sexgong.data.SexGongRepository
import com.shaun.sexgong.data.StatsUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CeremonyState(
    val visible: Boolean = false,
    val fromName: String = "",
    val toNames: String = "",
    val positionLabel: String = "",
    val positionGlyph: String = "🔔",
    val asReceiver: Boolean = true,
)

data class UiBag(
    val ready: Boolean = false,
    val state: AppStateEntity? = null,
    val circle: CircleEntity? = null,
    val members: List<MembershipEntity> = emptyList(),
    val selectedTargetIds: Set<String> = emptySet(),
    val positionId: String = "none",
    val gongs: List<GongUi> = emptyList(),
    val stats: StatsUi? = null,
    val cooldownRemainingMs: Long = 0L,
    val statusMessage: String? = null,
    val ceremony: CeremonyState = CeremonyState(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SexGongApp).repository
    private val dao = AppDatabase.get(app).dao()

    private val _ui = MutableStateFlow(UiBag())
    val ui: StateFlow<UiBag> = _ui.asStateFlow()

    private var circleJob: Job? = null

    init {
        viewModelScope.launch { repo.ensureState() }
        viewModelScope.launch {
            while (true) {
                val st = _ui.value.state
                val remaining = cooldownRemaining(st)
                if (_ui.value.cooldownRemainingMs != remaining) {
                    _ui.value = _ui.value.copy(cooldownRemainingMs = remaining)
                }
                delay(1000)
            }
        }
        viewModelScope.launch {
            repo.state.collectLatest { st ->
                val cid = st?.activeCircleId
                val pid = st?.activeProfileId
                if (cid == null || pid == null) {
                    circleJob?.cancel()
                    _ui.value = UiBag(
                        ready = false,
                        state = st,
                        ceremony = _ui.value.ceremony,
                        statusMessage = _ui.value.statusMessage,
                    )
                } else {
                    val circ = dao.getCircle(cid)
                    startCircleObservers(cid, pid, st, circ)
                }
            }
        }
    }

    private fun startCircleObservers(
        circleId: String,
        profileId: String,
        initialState: AppStateEntity,
        circ: CircleEntity?,
    ) {
        circleJob?.cancel()
        circleJob = viewModelScope.launch {
            launch {
                repo.state.collect { st ->
                    patch {
                        copy(
                            state = st,
                            selectedTargetIds = st?.lastTargetIdsCsv
                                ?.split(",")
                                ?.filter { it.isNotBlank() }
                                ?.toSet()
                                .orEmpty(),
                            positionId = st?.lastPositionId ?: "none",
                            cooldownRemainingMs = cooldownRemaining(st),
                            ready = st?.activeProfileId != null && st.activeCircleId != null,
                        )
                    }
                }
            }
            launch {
                repo.members(circleId).collect { members ->
                    patch { copy(members = members, circle = circ ?: circle) }
                }
            }
            launch {
                repo.gongsUi(circleId, profileId).collect { gongs ->
                    // re-bind if profile switches — cancelled by parent when state changes
                    patch { copy(gongs = gongs) }
                }
            }
            // Re-subscribe gongs/stats when profile changes within same circle
            launch {
                repo.state.collectLatest { st ->
                    val me = st?.activeProfileId ?: return@collectLatest
                    if (st.activeCircleId != circleId) return@collectLatest
                    launch {
                        repo.gongsUi(circleId, me).collect { gongs -> patch { copy(gongs = gongs) } }
                    }
                    launch {
                        repo.statsFlow(circleId, me).collect { stats -> patch { copy(stats = stats) } }
                    }
                }
            }
            launch {
                // keep circle entity fresh for invite codes
                while (true) {
                    val c = dao.getCircle(circleId)
                    patch { copy(circle = c) }
                    delay(5000)
                }
            }
            patch {
                copy(
                    ready = true,
                    state = initialState,
                    circle = circ,
                    selectedTargetIds = initialState.lastTargetIdsCsv
                        .split(",")
                        .filter { it.isNotBlank() }
                        .toSet(),
                    positionId = initialState.lastPositionId,
                    cooldownRemainingMs = cooldownRemaining(initialState),
                )
            }
        }
    }

    private fun patch(block: UiBag.() -> UiBag) {
        _ui.value = _ui.value.block()
    }

    private fun cooldownRemaining(st: AppStateEntity?): Long {
        val last = st?.lastGongAt ?: 0L
        return (last + SexGongRepository.COOLDOWN_MS - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun createCircle(yourName: String, partnerName: String) {
        viewModelScope.launch {
            repo.createCircleLocal(yourName, partnerName.ifBlank { null })
            setStatus("Circle created. The gong awaits.")
        }
    }

    fun joinCircle(code: String, yourName: String) {
        viewModelScope.launch {
            val ok = repo.joinWithCode(code, yourName)
            setStatus(
                if (ok) "Joined the circle."
                else "Invalid or expired code (demo: create on this device first).",
            )
        }
    }

    fun toggleTarget(id: String) {
        viewModelScope.launch {
            val me = dao.getState()?.activeProfileId
            if (id == me) return@launch
            val cur = _ui.value.selectedTargetIds.toMutableSet()
            if (!cur.add(id)) cur.remove(id)
            repo.setTargets(cur.toList())
        }
    }

    fun selectAllOthers() {
        viewModelScope.launch {
            val me = dao.getState()?.activeProfileId
            val ids = _ui.value.members.map { it.profileId }.filter { it != me }
            repo.setTargets(ids)
        }
    }

    fun setPosition(id: String) {
        viewModelScope.launch { repo.setPosition(id) }
    }

    fun gong() {
        viewModelScope.launch {
            val bag = _ui.value
            val result = repo.sendGong(bag.selectedTargetIds.toList(), bag.positionId)
            val ctx = getApplication<Application>()
            when (result) {
                is GongResult.Success -> {
                    GongPlayer.play(ctx)
                    val pos = Positions.byId(bag.positionId)
                    val toNames = bag.members
                        .filter { it.profileId in bag.selectedTargetIds }
                        .joinToString(", ") { it.displayNameFrozen }
                    val fromName = bag.members
                        .firstOrNull { it.profileId == bag.state?.activeProfileId }
                        ?.displayNameFrozen ?: "You"
                    patch {
                        copy(
                            ceremony = CeremonyState(
                                visible = true,
                                fromName = fromName,
                                toNames = toNames,
                                positionLabel = pos.label,
                                positionGlyph = pos.glyph,
                                asReceiver = false,
                            )
                        )
                    }
                    NotificationHelper.notifyGong(ctx, fromName, pos.label, openCeremony = false)
                    setStatus("The gong has sounded.")
                }
                is GongResult.Cooldown -> {
                    val sec = (result.remainingMs / 1000).toInt()
                    setStatus("Cooldown: ${sec / 60}m ${String.format("%02d", sec % 60)}s")
                }
                GongResult.NoTargets -> setStatus("Pick at least one person.")
                GongResult.NotReady -> setStatus("Finish setup first.")
            }
        }
    }

    fun dismissCeremony() {
        patch { copy(ceremony = ceremony.copy(visible = false)) }
    }

    fun showCeremonyFromIntent(from: String?, position: String?) {
        val pos = Positions.all.firstOrNull { it.label == position } ?: Positions.byId("none")
        patch {
            copy(
                ceremony = CeremonyState(
                    visible = true,
                    fromName = from ?: "Someone",
                    toNames = "you",
                    positionLabel = pos.label,
                    positionGlyph = pos.glyph,
                    asReceiver = true,
                )
            )
        }
        GongPlayer.play(getApplication())
    }

    fun switchProfile(id: String) {
        viewModelScope.launch { repo.switchProfile(id) }
    }

    fun addFriend(name: String) {
        viewModelScope.launch {
            repo.addFriend(name)
            setStatus("Added to the circle.")
        }
    }

    fun refreshInvite() {
        viewModelScope.launch {
            val code = repo.refreshInviteCode()
            setStatus(if (code != null) "New invite code: $code (3 days)" else "No circle.")
            val cid = dao.getState()?.activeCircleId
            if (cid != null) {
                val c = dao.getCircle(cid)
                patch { copy(circle = c) }
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            setStatus("History cleared.")
        }
    }

    fun setFullScreen(enabled: Boolean) {
        viewModelScope.launch { repo.setFullScreen(enabled) }
    }

    fun clearStatus() {
        setStatus(null)
    }

    private fun setStatus(msg: String?) {
        patch { copy(statusMessage = msg) }
    }
}
