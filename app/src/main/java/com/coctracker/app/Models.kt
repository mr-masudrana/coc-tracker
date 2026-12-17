package com.coctracker.app

import kotlinx.serialization.Serializable

@Serializable
data class ClanRef(val tag: String = "", val name: String = "", val clanLevel: Int = 0)

@Serializable
data class Item(
    val name: String = "",
    val level: Int = 0,
    val maxLevel: Int = 0,
    val village: String = "home",
)

@Serializable
data class Player(
    val tag: String = "",
    val name: String = "",
    val townHallLevel: Int = 0,
    val townHallWeaponLevel: Int? = null,
    val expLevel: Int = 0,
    val trophies: Int = 0,
    val bestTrophies: Int = 0,
    val warStars: Int = 0,
    val role: String? = null,
    val donations: Int = 0,
    val donationsReceived: Int = 0,
    val builderHallLevel: Int? = null,
    val builderBaseTrophies: Int = 0,
    val clan: ClanRef? = null,
    val troops: List<Item> = emptyList(),
    val spells: List<Item> = emptyList(),
    val heroes: List<Item> = emptyList(),
    val heroEquipment: List<Item> = emptyList(),
    val squads: List<Item> = emptyList(),
    val guardians: List<Item> = emptyList(),
)

@Serializable
data class ClanMember(
    val tag: String = "",
    val name: String = "",
    val role: String = "member",
    val townHallLevel: Int = 0,
    val trophies: Int = 0,
    val donations: Int = 0,
    val donationsReceived: Int = 0,
    val clanRank: Int = 0,
)

@Serializable
data class Clan(
    val tag: String = "",
    val name: String = "",
    val description: String = "",
    val type: String = "",
    val clanLevel: Int = 0,
    val clanPoints: Int = 0,
    val members: Int = 0,
    val requiredTrophies: Int = 0,
    val requiredTownhallLevel: Int = 0,
    val warWins: Int = 0,
    val warTies: Int = 0,
    val warLosses: Int = 0,
    val warWinStreak: Int = 0,
    val isWarLogPublic: Boolean = false,
    val memberList: List<ClanMember> = emptyList(),
)

data class SavedTag(val tag: String, val name: String, val th: Int = 0)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val msg: String) : UiState<Nothing>
}

sealed interface Session {
    data object Loading : Session
    data object LoggedOut : Session
    data class In(val active: SavedTag, val accounts: List<SavedTag>) : Session
}

data class ClanUi(
    val clan: Clan,
    val updatedAt: Long = 0L,
    val refreshing: Boolean = false,
    val note: String? = null,
)

// ---------- ক্ল্যান ওয়ার ও CWL ----------
@Serializable
data class WarAttack(
    val attackerTag: String = "",
    val defenderTag: String = "",
    val stars: Int = 0,
    val destructionPercentage: Double = 0.0,
    val order: Int = 0,
)

@Serializable
data class WarMember(
    val tag: String = "",
    val name: String = "",
    val townhallLevel: Int = 0,
    val mapPosition: Int = 0,
    val attacks: List<WarAttack> = emptyList(),
    val opponentAttacks: Int = 0,
)

@Serializable
data class WarClan(
    val tag: String = "",
    val name: String = "",
    val clanLevel: Int = 0,
    val attacks: Int = 0,
    val stars: Int = 0,
    val destructionPercentage: Double = 0.0,
    val expEarned: Int = 0,
    val members: List<WarMember> = emptyList(),
)

@Serializable
data class ClanWar(
    val state: String = "notInWar", // notInWar, preparation, inWar, warEnded
    val teamSize: Int = 0,
    val attacksPerMember: Int = 2,
    val preparationStartTime: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val clan: WarClan = WarClan(),
    val opponent: WarClan = WarClan(),
)

@Serializable
data class WarLogEntry(
    val result: String? = null, // win, lose, tie; CWL এন্ট্রিতে null
    val endTime: String = "",
    val teamSize: Int = 0,
    val attacksPerMember: Int = 2,
    val clan: WarClan = WarClan(),
    val opponent: WarClan = WarClan(),
)

@Serializable
data class WarLog(val items: List<WarLogEntry> = emptyList())

@Serializable
data class LeagueMember(val tag: String = "", val name: String = "", val townHallLevel: Int = 0)

@Serializable
data class LeagueClan(
    val tag: String = "",
    val name: String = "",
    val clanLevel: Int = 0,
    val members: List<LeagueMember> = emptyList(),
)

@Serializable
data class LeagueRound(val warTags: List<String> = emptyList())

@Serializable
data class LeagueGroup(
    val state: String = "",
    val season: String = "",
    val clans: List<LeagueClan> = emptyList(),
    val rounds: List<LeagueRound> = emptyList(),
)

/** রাউন্ডের আসল যুদ্ধগুলো (warTag থেকে আনা) */
@Serializable
data class CwlRound(val round: Int, val wars: List<ClanWar>)

@Serializable
data class CwlUi(val group: LeagueGroup, val rounds: List<CwlRound>)

/** ক্যাশসহ তথ্য: key = ট্যাগ, যাতে অন্য ক্ল্যানের পুরনো তথ্য ভুল করে না দেখায় */
data class Cached<T>(
    val key: String,
    val value: T,
    val updatedAt: Long = 0L,
    val refreshing: Boolean = false,
    val note: String? = null,
)
