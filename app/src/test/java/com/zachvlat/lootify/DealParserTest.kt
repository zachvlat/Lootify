package com.zachvlat.lootify

import com.zachvlat.lootify.data.Store
import com.zachvlat.lootify.network.DealParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class DealParserTest {

    private val parser = DealParser()

    private fun deal(id: String, title: String, store: String, sale: String, normal: String, gameId: String = "g-$id") =
        """{"dealID":"$id","gameID":"$gameId","title":"$title","storeID":"$store","salePrice":"$sale","normalPrice":"$normal","lastChange":1765800000}"""

    @Test
    fun keepsOnlyPaidGamesThatAreFree() {
        val json = "[" + listOf(
            deal("a", "Giveaway", "25", "0.00", "19.99"),
            deal("b", "Free To Play", "1", "0.00", "0.00"),
            deal("c", "Discounted", "1", "4.99", "19.99")
        ).joinToString(",") + "]"

        val games = parser.parse(json)

        assertEquals(listOf("Giveaway"), games.map { it.title })
        assertEquals(Store.EPIC, games[0].source)
        assertEquals("https://www.cheapshark.com/redirect?dealID=a", games[0].gameLink)
    }

    @Test
    fun dropsDuplicateTitlesAcrossStores() {
        val json = "[" + deal("a", "Same Game", "1", "0.00", "9.99") + "," +
            deal("b", "same game", "7", "0.00", "9.99") + "]"
        assertEquals(1, parser.parse(json).size)
    }

    @Test
    fun idIsGameIdSoItStaysStableWhenTheListedStoreFlips() {
        val steamFirst = "[" + deal("steam-deal", "Same Game", "1", "0.00", "9.99", gameId = "42") + "," +
            deal("epic-deal", "Same Game", "25", "0.00", "9.99", gameId = "42") + "]"
        val epicFirst = "[" + deal("epic-deal", "Same Game", "25", "0.00", "9.99", gameId = "42") + "," +
            deal("steam-deal", "Same Game", "1", "0.00", "9.99", gameId = "42") + "]"

        val first = parser.parse(steamFirst).single()
        val second = parser.parse(epicFirst).single()

        assertEquals("42", first.id)
        assertEquals(first.id, second.id)
        assertEquals("https://www.cheapshark.com/redirect?dealID=epic-deal", second.gameLink)
    }

    @Test
    fun fallsBackToDealIdWhenGameIdIsMissing() {
        val json = """[{"dealID":"d1","title":"X","storeID":"1","salePrice":"0.00","normalPrice":"5.00"}]"""
        assertEquals("d1", parser.parse(json).single().id)
    }

    @Test
    fun mapsKnownStoreIds() {
        assertEquals(Store.STEAM, parser.storeFor("1"))
        assertEquals(Store.GOG, parser.storeFor("7"))
        assertEquals(Store.FANATICAL, parser.storeFor("15"))
        assertEquals(Store.OTHER, parser.storeFor("999"))
    }

    @Test
    fun formatsUnixSeconds() {
        val default = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            assertEquals("15/12/2025", parser.formatDate(1765800000))
            assertEquals("", parser.formatDate(0))
        } finally {
            TimeZone.setDefault(default)
        }
    }
}
