package com.coctracker.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.KSerializer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** এর চেয়ে নতুন ক্যাশ থাকলে নেটওয়ার্কে যাওয়া হয় না; টেনে রিফ্রেশ করলে সবসময় যায় */
private const val TTL_MS = 10 * 60 * 1000L

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val data = GameData.load(app)
    private val store = TagStore(app)
    private val cache = DiskCache(app)
    private val jobs = HashMap<String, Job>()

    val session: StateFlow<Session> =
        store.session.stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    val savedTags: StateFlow<List<SavedTag>> =
        store.tags.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun launchOnce(key: String, block: suspend () -> Unit) {
        jobs[key]?.cancel()
        jobs[key] = viewModelScope.launch { block() }
    }

    // ---- লগইন ----
    private val _login = MutableStateFlow<UiState<Player>>(UiState.Idle)
    val login = _login.asStateFlow()

    fun findAccount(tag: String) {
        viewModelScope.launch {
            _login.value = UiState.Loading
            _login.value = try {
                val p = Net.api.player(apiTag(tag))
                cache.write("p_$tag.json", Player.serializer(), p) // লগইনের পরই হোম ক্যাশ থেকে খুলবে
                UiState.Success(p)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiState.Error(friendlyError(e))
            }
        }
    }

    fun confirmLogin(p: Player) {
        viewModelScope.launch {
            store.addAccount(SavedTag(p.tag.removePrefix("#"), p.name, p.townHallLevel))
            _login.value = UiState.Idle
        }
    }

    fun resetLogin() { _login.value = UiState.Idle }

    fun switchAccount(tag: String) { viewModelScope.launch { store.setActive(tag) } }

    fun logout(tag: String) { viewModelScope.launch { store.removeAccount(tag) } }

    // ---- ক্যাশসহ লোড: আগে জমানো তথ্য দেখায়, পুরনো হলে পেছনে রিফ্রেশ করে ----
    private fun loadPlayerInto(
        key: String,
        flow: MutableStateFlow<UiState<PlayerUi>>,
        tag: String,
        force: Boolean,
        onFresh: suspend (Player) -> Unit,
    ) {
        launchOnce(key) {
            val current = (flow.value as? UiState.Success)?.data
                ?.takeIf { it.player.tag.removePrefix("#") == tag }
            var base: PlayerUi? = current
            if (base == null) {
                cache.read("p_$tag.json", Player.serializer())?.let { (p, at) ->
                    base = buildProgress(p, data).copy(updatedAt = at)
                }
            }
            val b = base
            if (b != null) {
                if (!force && System.currentTimeMillis() - b.updatedAt < TTL_MS) {
                    flow.value = UiState.Success(b.copy(refreshing = false, note = null))
                    return@launchOnce
                }
                flow.value = UiState.Success(b.copy(refreshing = true, note = null))
            } else {
                flow.value = UiState.Loading
            }
            try {
                val p = Net.api.player(apiTag(tag))
                cache.write("p_$tag.json", Player.serializer(), p)
                onFresh(p)
                flow.value = UiState.Success(buildProgress(p, data).copy(updatedAt = System.currentTimeMillis()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = friendlyError(e)
                flow.value = if (b != null) UiState.Success(b.copy(refreshing = false, note = msg)) else UiState.Error(msg)
            }
        }
    }

    // ---- আমার প্রোফাইল (হোম, বিল্ডার, ক্ল্যান ও অ্যাকাউন্ট ট্যাব) ----
    private val _me = MutableStateFlow<UiState<PlayerUi>>(UiState.Idle)
    val me = _me.asStateFlow()

    private fun meInto(tag: String, force: Boolean) =
        loadPlayerInto("me", _me, tag, force) { p ->
            store.updateAccount(SavedTag(tag, p.name, p.townHallLevel))
        }

    fun loadMe(tag: String) = meInto(tag, false)
    fun refreshMe(tag: String) = meInto(tag, true)

    // ---- যেকোনো প্লেয়ার ----
    private val _player = MutableStateFlow<UiState<PlayerUi>>(UiState.Idle)
    val player = _player.asStateFlow()

    private fun playerInto(tag: String, force: Boolean) =
        loadPlayerInto("player", _player, tag, force) { p ->
            if (savedTags.value.any { it.tag == tag }) {
                store.save(SavedTag(tag, p.name, p.townHallLevel)) // নাম ও TH হালনাগাদ
            }
        }

    fun loadPlayer(tag: String) = playerInto(tag, false)
    fun refreshPlayer(tag: String) = playerInto(tag, true)

    // ---- যেকোনো ক্ল্যান ----
    private val _clan = MutableStateFlow<UiState<ClanUi>>(UiState.Idle)
    val clan = _clan.asStateFlow()

    private fun clanInto(tag: String, force: Boolean) {
        launchOnce("clan") {
            val current = (_clan.value as? UiState.Success)?.data
                ?.takeIf { it.clan.tag.removePrefix("#") == tag }
            var base: ClanUi? = current
            if (base == null) {
                cache.read("c_$tag.json", Clan.serializer())?.let { (c, at) ->
                    base = ClanUi(c, updatedAt = at)
                }
            }
            val b = base
            if (b != null) {
                if (!force && System.currentTimeMillis() - b.updatedAt < TTL_MS) {
                    _clan.value = UiState.Success(b.copy(refreshing = false, note = null))
                    return@launchOnce
                }
                _clan.value = UiState.Success(b.copy(refreshing = true, note = null))
            } else {
                _clan.value = UiState.Loading
            }
            try {
                val c = Net.api.clan(apiTag(tag))
                cache.write("c_$tag.json", Clan.serializer(), c)
                _clan.value = UiState.Success(ClanUi(c, updatedAt = System.currentTimeMillis()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = friendlyError(e)
                _clan.value = if (b != null) UiState.Success(b.copy(refreshing = false, note = msg)) else UiState.Error(msg)
            }
        }
    }

    fun loadClan(tag: String) = clanInto(tag, false)
    fun refreshClan(tag: String) = clanInto(tag, true)

    // ---- ওয়ার, ওয়ার লগ ও CWL (ক্যাশসহ) ----
    private fun <T> loadCachedGeneric(
        jobKey: String,
        flow: MutableStateFlow<UiState<Cached<T>>>,
        key: String,
        file: String,
        ser: KSerializer<T>,
        ttl: Long,
        force: Boolean,
        onError: (Exception) -> String,
        fetch: suspend () -> T,
    ) {
        launchOnce(jobKey) {
            val current = (flow.value as? UiState.Success)?.data?.takeIf { it.key == key }
            var base: Cached<T>? = current
            if (base == null) {
                cache.read(file, ser)?.let { (v, at) -> base = Cached(key, v, at) }
            }
            val b = base
            if (b != null) {
                if (!force && System.currentTimeMillis() - b.updatedAt < ttl) {
                    flow.value = UiState.Success(b.copy(refreshing = false, note = null))
                    return@launchOnce
                }
                flow.value = UiState.Success(b.copy(refreshing = true, note = null))
            } else {
                flow.value = UiState.Loading
            }
            try {
                val v = fetch()
                cache.write(file, ser, v)
                flow.value = UiState.Success(Cached(key, v, System.currentTimeMillis()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = onError(e)
                flow.value = if (b != null) UiState.Success(b.copy(refreshing = false, note = msg)) else UiState.Error(msg)
            }
        }
    }

    private val _war = MutableStateFlow<UiState<Cached<ClanWar>>>(UiState.Idle)
    val war = _war.asStateFlow()

    private fun warInto(tag: String, force: Boolean) = loadCachedGeneric(
        "war", _war, tag, "war_$tag.json", ClanWar.serializer(), 2 * 60 * 1000L, force,
        { warError(it, "বর্তমান যুদ্ধের তথ্য পাওয়া যায়নি") },
    ) { Net.api.currentWar(apiTag(tag)) }

    fun loadWar(tag: String) = warInto(tag, false)
    fun refreshWar(tag: String) = warInto(tag, true)

    private val _warLog = MutableStateFlow<UiState<Cached<WarLog>>>(UiState.Idle)
    val warLog = _warLog.asStateFlow()

    private fun warLogInto(tag: String, force: Boolean) = loadCachedGeneric(
        "warlog", _warLog, tag, "warlog_$tag.json", WarLog.serializer(), TTL_MS, force,
        { warError(it, "ওয়ার লগ পাওয়া যায়নি") },
    ) { Net.api.warLog(apiTag(tag)) }

    fun loadWarLog(tag: String) = warLogInto(tag, false)
    fun refreshWarLog(tag: String) = warLogInto(tag, true)

    private val _cwl = MutableStateFlow<UiState<Cached<CwlUi>>>(UiState.Idle)
    val cwl = _cwl.asStateFlow()

    /** লিগ গ্রুপ আনে, তারপর শুরু হওয়া প্রতিটি যুদ্ধ। শেষ হওয়া যুদ্ধ বদলায় না বলে আলাদা ক্যাশ থেকে নেয়। */
    private suspend fun fetchCwl(tag: String): CwlUi = coroutineScope {
        val group = Net.api.leagueGroup(apiTag(tag))
        val sem = Semaphore(6)
        val rounds = group.rounds.mapIndexed { i, r ->
            val real = r.warTags.filter { it.isNotBlank() && it != "#0" }
            val wars = real.map { wt ->
                async {
                    sem.withPermit {
                        val clean = wt.removePrefix("#")
                        val file = "cwlwar_$clean.json"
                        val cached = cache.read(file, ClanWar.serializer())?.first
                        if (cached != null && cached.state == "warEnded") {
                            cached
                        } else {
                            try {
                                Net.api.leagueWar(apiTag(clean)).also { cache.write(file, ClanWar.serializer(), it) }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                cached
                            }
                        }
                    }
                }
            }.awaitAll().filterNotNull()
            CwlRound(i + 1, wars)
        }
        CwlUi(group, rounds)
    }

    private fun cwlInto(tag: String, force: Boolean) = loadCachedGeneric(
        "cwl", _cwl, tag, "cwl_$tag.json", CwlUi.serializer(), 5 * 60 * 1000L, force,
        { warError(it, "এই ক্ল্যান এখন CWL-এ নেই। CWL মাসের শুরুর দিকে এক সপ্তাহ চলে।") },
    ) { fetchCwl(tag) }

    fun loadCwl(tag: String) = cwlInto(tag, false)
    fun refreshCwl(tag: String) = cwlInto(tag, true)

    fun toggleSave(tag: String, name: String, th: Int) {
        viewModelScope.launch {
            if (savedTags.value.any { it.tag == tag }) store.remove(tag)
            else store.save(SavedTag(tag, name, th))
        }
    }

    fun remove(tag: String) {
        viewModelScope.launch { store.remove(tag) }
    }
}
