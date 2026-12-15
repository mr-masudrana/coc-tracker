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
