package com.zachvlat.lootify.network

import com.zachvlat.lootify.data.FreeGame
import com.zachvlat.lootify.data.Store
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale

class RssParser {

    fun parse(xml: String): List<FreeGame> {
        val games = mutableListOf<FreeGame>()

        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType
        var currentEntry: MutableMap<String, String>? = null
        var inAuthor = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "entry" -> {
                            currentEntry = mutableMapOf()
                        }
                        "author" -> {
                            inAuthor = true
                        }
                        "title" -> {
                            if (!inAuthor) {
                                currentEntry?.put("title", parser.nextText() ?: "")
                            }
                        }
                        "link" -> {
                            val href = parser.getAttributeValue(null, "href")
                            if (href != null && currentEntry?.containsKey("link") != true) {
                                currentEntry?.put("link", href)
                            }
                        }
                        "id" -> {
                            if (!inAuthor) {
                                currentEntry?.put("id", parser.nextText() ?: "")
                            }
                        }
                        "published" -> {
                            if (!inAuthor) {
                                currentEntry?.put("published", parser.nextText() ?: "")
                            }
                        }
                        "name" -> {
                            if (inAuthor) {
                                currentEntry?.put("author", parser.nextText() ?: "")
                            }
                        }
                        "content" -> {
                            val content = parser.nextText() ?: ""
                            val gameLink = extractGameLink(content)
                            if (gameLink != null) {
                                currentEntry?.put("gameLink", gameLink)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "author") {
                        inAuthor = false
                    }
                    if (parser.name == "entry" && currentEntry != null) {
                        val title = currentEntry["title"] ?: ""
                        val gameLink = currentEntry["gameLink"] ?: currentEntry["link"] ?: ""
                        val id = currentEntry["id"] ?: ""

                        if (title.isNotBlank() && gameLink.isNotBlank() && id.isNotBlank()) {
                            games.add(
                                FreeGame(
                                    id = id,
                                    title = cleanTitle(title),
                                    gameLink = gameLink,
                                    postLink = currentEntry["link"] ?: "",
                                    author = currentEntry["author"] ?: "",
                                    publishedDate = formatDate(currentEntry["published"] ?: ""),
                                    source = detectSource(title, gameLink)
                                )
                            )
                        }
                        currentEntry = null
                    }
                }
            }
            eventType = parser.next()
        }

        return games.distinctBy { it.title.lowercase() }
    }

    internal fun extractGameLink(content: String): String? {
        val labeled = Regex("""href="([^"]+)"[^>]*>\[link]""").find(content)?.groupValues?.get(1)
        if (labeled != null && !labeled.contains("reddit.com")) {
            return labeled
        }

        return Regex("""href="([^"]+)"""").findAll(content)
            .map { it.groupValues[1] }
            .firstOrNull { !it.contains("reddit.com") && Store.from(it) != Store.OTHER }
    }

    internal fun detectSource(title: String, gameLink: String): Store = Store.from(title + gameLink)

    internal fun cleanTitle(title: String): String {
        var cleaned = title
        val patterns = listOf(
            """\[.*?]""".toRegex(),
            """\(.*?\)""".toRegex()
        )
        for (pattern in patterns) {
            cleaned = pattern.replace(cleaned, "")
        }
        return cleaned.trim()
    }

    internal fun formatDate(rawDate: String): String {
        return try {
            val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
            val output = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            output.format(input.parse(rawDate)!!)
        } catch (e: Exception) {
            rawDate.take(10)
        }
    }
}
