package com.foxdrop.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A cosmetic Kollin wants; the name and picture are kept so the list shows without a network call. */
data class Wish(val id: String, val name: String, val type: String, val image: String?)

enum class AlertKind(val key: String, val title: String, val blurb: String) {
    WISHLIST("wishlist", "Wishlist in the shop", "When something on your wishlist shows up in the Item Shop"),
    SHOP("shop", "Item Shop reset", "Once a day when the shop changes"),
    UPDATES("updates", "Updates & downtime", "New patches, server maintenance, outages, and when servers come back"),
    NEWS("news", "News", "New in-game news posts and Epic notices"),
    COSMETICS("cosmetics", "New cosmetics", "When new skins, emotes and more are added to the game files"),
    EVENTS("events", "Live events", "A day, an hour and 10 minutes before a live event, when it goes live, and when a new one is announced"),
    SPRITES("sprites", "New Sprites", "When a new Sprite or a new form of one comes out"),
    CHAT("chat", "Fox Chat & tips", "New Fox Chat messages and event tips from your crew"),
    APP("app", "Fox Drop updates", "When a new version of Fox Drop is ready to download");

    companion object {
        /** The Play build is updated by Play, so it never offers its own updates. */
        val shown get() = entries.filter { it != APP || BuildConfig.SELF_UPDATE }
    }
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("foxdrop", Context.MODE_PRIVATE)

    private val _wishes = MutableStateFlow(loadWishes())
    private val _myEvents = MutableStateFlow(LiveEvent.parseList(sp.getString("my_events", "[]"), custom = true))
    /** Events Kollin typed in himself. */
    val myEvents: StateFlow<List<LiveEvent>> = _myEvents
    val wishes: StateFlow<List<Wish>> = _wishes

    /**
     * The pirate-season opening fox runs from pirateFrom until pirateUntil (config.json; a UTC instant
     * like 2026-11-01T08:00:00Z, or a plain date meaning local midnight). Kept here so it works on the
     * first open of the season, before config.json has loaded, and offline.
     */
    fun setPirateSeason(from: String, until: String) = sp.edit().putString("pirate_from", from).putString("pirate_until", until).apply()
    fun pirateNow(now: Long = System.currentTimeMillis()): Boolean {
        val from = moment(sp.getString("pirate_from", "").orEmpty()) ?: return false
        val until = moment(sp.getString("pirate_until", "").orEmpty())
        return now >= from && (until == null || now < until)
    }
    /**
     * The Santa fox, same rules. The 2026 dates are the defaults, so it plays on the very first open after
     * the update, before config.json has loaded.
     */
    fun setSantaSeason(from: String, until: String) = sp.edit().putString("santa_from", from).putString("santa_until", until).apply()
    fun santaNow(now: Long = System.currentTimeMillis()): Boolean {
        val from = moment(sp.getString("santa_from", "2026-12-17").orEmpty()) ?: return false
        val until = moment(sp.getString("santa_until", "2027-01-09").orEmpty())
        return now >= from && (until == null || now < until)
    }
    /** Which opening the fox plays today. */
    fun openingNow() = when { santaNow() -> Opening.SANTA; pirateNow() -> Opening.PIRATE; else -> Opening.CHUTE }
    private fun moment(s: String): Long? = if (s.isBlank()) null else
        runCatching { Instant.parse(s).toEpochMilli() }
            .recoverCatching { LocalDate.parse(s).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            .getOrNull()

    fun enabled(kind: AlertKind) = sp.getBoolean("alert_${kind.key}", true)
    fun setEnabled(kind: AlertKind, on: Boolean) = sp.edit().putBoolean("alert_${kind.key}", on).apply()

    fun isWished(id: String) = _wishes.value.any { it.id == id }
    fun toggleWish(w: Wish) {
        val now = _wishes.value.toMutableList()
        if (!now.removeAll { it.id == w.id }) now.add(0, w)
        setWishes(now)
    }

    /** Replaces the whole wishlist; also how a linked device's copy arrives (see Sync.kt). */
    fun setWishes(list: List<Wish>) {
        _wishes.value = list
        sp.edit().putString("wishes", org.json.JSONArray(list.map {
            JSONObject().put("id", it.id).put("name", it.name).put("type", it.type).put("image", it.image ?: "")
        }).toString()).apply()
    }

    private fun loadWishes(): List<Wish> = runCatching {
        val a = org.json.JSONArray(sp.getString("wishes", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map {
            Wish(it.getString("id"), it.optString("name"), it.optString("type"), it.optString("image").ifBlank { null })
        }
    }.getOrDefault(emptyList())

    fun addEvent(e: LiveEvent) = saveMine(_myEvents.value.filter { it.id != e.id } + e)
    fun removeEvent(id: String) = saveMine(_myEvents.value.filter { it.id != id })
    private fun saveMine(list: List<LiveEvent>) {
        // Anything more than a day over is dropped so the list tidies itself.
        val keep = list.filter { !it.isOver(java.time.Instant.now().minus(java.time.Duration.ofDays(1))) }
        _myEvents.value = keep
        sp.edit().putString("my_events", org.json.JSONArray(keep.map { it.toJson() }).toString()).apply()
    }

    /** The last events.json that downloaded, kept so alarms can be re-armed after a reboot with no network. */
    var remoteEvents: String?
        get() = sp.getString("remote_events", null)
        set(v) = sp.edit().putString("remote_events", v).apply()

    /** The last Fortnite name and platform looked up on the Stats screen, so it opens ready to go. */
    var statsName: String
        get() = sp.getString("stats_name", "") ?: ""
        set(v) = sp.edit().putString("stats_name", v).apply()
    var statsPlatform: String
        get() = sp.getString("stats_platform", "psn") ?: "psn"   // Kollin plays on PlayStation
        set(v) = sp.edit().putString("stats_platform", v).apply()

    /** The last sprites.json that downloaded, so the Sprites tab works offline. */
    var remoteSprites: String?
        get() = sp.getString("remote_sprites", null)
        set(v) = sp.edit().putString("remote_sprites", v).apply()

    /** Sprites Kollin has collected, as "family:variant" keys. */
    private val _sprites = MutableStateFlow(sp.getStringSet("sprites_got", emptySet()) ?: emptySet())
    val spritesGot: StateFlow<Set<String>> = _sprites

    /** The last good winterfest.json, and the ids of the presents Kollin has opened. */
    var remoteWinterfest: String?
        get() = sp.getString("remote_winterfest", null)
        set(v) = sp.edit().putString("remote_winterfest", v).apply()
    private val _presents = MutableStateFlow(sp.getStringSet("presents_opened", emptySet())!!.toSet())
    val presentsOpened: StateFlow<Set<String>> = _presents
    fun setPresents(ids: Set<String>) {
        _presents.value = ids
        sp.edit().putStringSet("presents_opened", ids).apply()
    }

    fun toggleSprite(key: String) = setSprites(if (key in _sprites.value) _sprites.value - key else _sprites.value + key)
    fun setSprites(keys: Set<String>) {
        _sprites.value = keys
        sp.edit().putStringSet("sprites_got", keys).apply()
    }

    /** The shared profile this phone is linked into, or null when it isn't linked to a computer. */
    var profileId: String?
        get() = sp.getString("profile_id", null)
        set(v) = sp.edit().putString("profile_id", v).apply()

    /** Official crew events from Firestore, in the events.json shape; kept for the same offline reason. */
    var cloudEvents: String?
        get() = sp.getString("cloud_events", null)
        set(v) = sp.edit().putString("cloud_events", v).apply()

    /** Set by the chat screen's state so the background watcher knows whether to look at chat and tips. */
    var crewActive: Boolean
        get() = sp.getBoolean("crew_active", false)
        set(v) = sp.edit().putBoolean("crew_active", v).apply()
    var crewAdmin: Boolean
        get() = sp.getBoolean("crew_admin", false)
        set(v) = sp.edit().putBoolean("crew_admin", v).apply()

    /** Server time of the newest chat message already seen, so the watcher only alerts on newer ones. */
    var chatSeenAt: Long
        get() = sp.getLong("chat_seen_at", 0)
        set(v) = sp.edit().putLong("chat_seen_at", v).apply()

    /** People this phone chose to hide in chat. Local only; reporting is what reaches the admin. */
    private val _blocked = MutableStateFlow(sp.getStringSet("blocked", emptySet()) ?: emptySet())
    val blocked: StateFlow<Set<String>> = _blocked
    fun block(uid: String) {
        _blocked.value = _blocked.value + uid
        sp.edit().putStringSet("blocked", _blocked.value).apply()
    }

    /** Request codes of the alarms currently set, so the next reschedule can cancel them. */
    var alarmCodes: Set<String>
        get() = sp.getStringSet("alarm_codes", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("alarm_codes", v).apply()

    // Watcher memory: what the last check saw. Null means "never checked", which suppresses alerts on the first pass.
    fun seen(key: String): String? = sp.getString("seen_$key", null)
    fun setSeen(key: String, value: String) = sp.edit().putString("seen_$key", value).apply()
    fun seenSet(key: String): Set<String>? = sp.getStringSet("seenset_$key", null)
    fun setSeenSet(key: String, value: Set<String>) = sp.edit().putStringSet("seenset_$key", value).apply()

    /** A newer Fox Drop the watcher found on GitHub (version and APK link), or null when up to date. */
    var appUpdate: AppRelease?
        get() = sp.getString("app_update", null)?.split('\n')?.takeIf { it.size == 3 }?.let { AppRelease(it[0], it[1], it[2]) }
        set(v) = sp.edit().putString("app_update", v?.let { "${it.version}\n${it.title}\n${it.apkUrl}" }).apply()

    var lastCheck: Long
        get() = sp.getLong("last_check", 0)
        set(v) = sp.edit().putLong("last_check", v).apply()
}
