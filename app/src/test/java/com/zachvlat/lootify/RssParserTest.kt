package com.zachvlat.lootify

import com.zachvlat.lootify.data.Store
import com.zachvlat.lootify.network.RssParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RssParserTest {

    private val parser = RssParser()

    @Test
    fun storeLinkWinsOverRedditPostLink() {
        val content = """<table><tr><td><a href="https://www.reddit.com/r/Freegamestuff/comments/1xnlcv0/steam_game_fanatical_letter_quest/"><img src="x"/></a></td><td><span><a href="https://fant.cl/4zooMhG">[link]</a></span></td></tr></table>"""
        assertEquals("https://fant.cl/4zooMhG", parser.extractGameLink(content))
    }

    @Test
    fun fallsBackToTheFirstStoreLink() {
        val content = """<p>Epic World <a href="https://store.epicgames.com/p/epic-world-hunt-for-quest-4500b1">Epic World | Epic Games Store</a></p>"""
        assertEquals(
            "https://store.epicgames.com/p/epic-world-hunt-for-quest-4500b1",
            parser.extractGameLink(content)
        )
    }

    @Test
    fun ignoresRedditOnlyContent() {
        val content = """<a href="https://www.reddit.com/r/Freegamestuff/comments/1xnlcv0/steam_game/">x</a>"""
        assertNull(parser.extractGameLink(content))
    }

    @Test
    fun detectsSourceFromTitleOrLink() {
        assertEquals(Store.STEAM, parser.detectSource("[Steam] [Game] X", "https://store.steampowered.com/app/1/"))
        assertEquals(Store.GOG, parser.detectSource("[GOG] [Game] Y", "https://www.gog.com/en/game/y"))
        assertEquals(Store.OTHER, parser.detectSource("Free game", "https://example.com"))
    }

    @Test
    fun removesTagPrefixesFromTitles() {
        assertEquals(
            "Fanatical - Letter Quest: Grimm's Journey Remastered",
            parser.cleanTitle("[Steam] [Game] Fanatical - Letter Quest: Grimm's Journey Remastered")
        )
    }

    @Test
    fun formatsIsoDatesAndKeepsUnknownOnes() {
        assertEquals("04/11/2026", parser.formatDate("2026-11-04T11:00:07+00:00"))
        assertEquals("not-a-date", parser.formatDate("not-a-date"))
    }
}
