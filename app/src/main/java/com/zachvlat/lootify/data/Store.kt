package com.zachvlat.lootify.data

enum class Store(val displayName: String, val keywords: List<String>) {
    STEAM("Steam", listOf("steam")),
    EPIC("Epic Games", listOf("epic")),
    GOG("GOG", listOf("gog")),
    ITCH("Itch.io", listOf("itch.io")),
    MICROSOFT("Microsoft", listOf("microsoft", "xbox")),
    FANATICAL("Fanatical", listOf("fanatical")),
    OTHER("Other", emptyList());

    companion object {
        fun from(text: String): Store {
            val lower = text.lowercase()
            return entries.firstOrNull { store -> store.keywords.any { lower.contains(it) } } ?: OTHER
        }
    }
}
