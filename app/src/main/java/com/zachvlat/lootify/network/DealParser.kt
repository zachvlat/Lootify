package com.zachvlat.lootify.network

import com.zachvlat.lootify.data.FreeGame
import com.zachvlat.lootify.data.Store
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Parses CheapShark /deals JSON, keeping only paid games that are currently free. */
class DealParser {

    fun parse(json: String): List<FreeGame> {
        val array = JSONArray(json)
        val games = mutableListOf<FreeGame>()
        for (i in 0 until array.length()) {
            val deal = array.getJSONObject(i)
            val dealId = deal.optString("dealID")
            // gameID is the same on every store, so the ID stays stable when the listed deal changes.
            val gameId = deal.optString("gameID").ifBlank { dealId }
            val title = deal.optString("title")
            // upperPrice=0 can include always-free games; we only want 100%-off giveaways.
            val isGiveaway = deal.optString("salePrice").toDoubleOrNull() == 0.0 &&
                (deal.optString("normalPrice").toDoubleOrNull() ?: 0.0) > 0.0
            if (dealId.isBlank() || title.isBlank() || !isGiveaway) continue

            val link = "https://www.cheapshark.com/redirect?dealID=$dealId"
            games.add(
                FreeGame(
                    id = gameId,
                    title = title.trim(),
                    gameLink = link,
                    postLink = link,
                    author = "CheapShark",
                    publishedDate = formatDate(deal.optLong("lastChange")),
                    source = storeFor(deal.optString("storeID"))
                )
            )
        }
        return games.distinctBy { it.id }.distinctBy { it.title.lowercase() }
    }

    // IDs from https://www.cheapshark.com/api/1.0/stores
    internal fun storeFor(storeId: String): Store = when (storeId) {
        "1" -> Store.STEAM
        "7" -> Store.GOG
        "15" -> Store.FANATICAL
        "25" -> Store.EPIC
        else -> Store.OTHER
    }

    internal fun formatDate(epochSeconds: Long): String =
        if (epochSeconds <= 0) "" else SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(epochSeconds * 1000))
}
