package com.diversi.ntvapp.parser

import com.diversi.ntvapp.model.Channel
import java.io.BufferedReader
import java.io.StringReader
import java.util.UUID

object M3UParser {

    fun parse(content: String): List<Channel> {
        val channels = mutableListOf<Channel>()
        val reader = BufferedReader(StringReader(content))
        var line: String?
        var currentInfo: Map<String, String>? = null

        while (reader.readLine().also { line = it } != null) {
            val trimmed = line!!.trim()
            when {
                trimmed.startsWith("#EXTM3U") -> {
                    // Header line, skip
                }
                trimmed.startsWith("#EXTINF:") -> {
                    currentInfo = parseExtInf(trimmed)
                }
                trimmed.isNotEmpty() && !trimmed.startsWith("#") -> {
                    if (currentInfo != null) {
                        val channel = Channel(
                            id = UUID.randomUUID().toString(),
                            name = currentInfo["name"] ?: "Unknown",
                            url = trimmed,
                            logo = currentInfo["tvg-logo"] ?: "",
                            group = currentInfo["group-title"] ?: "General",
                            tvgId = currentInfo["tvg-id"] ?: "",
                            tvgName = currentInfo["tvg-name"] ?: "",
                            userAgent = currentInfo["user-agent"] ?: "",
                            referer = currentInfo["referer"] ?: ""
                        )
                        channels.add(channel)
                        currentInfo = null
                    }
                }
            }
        }
        return channels
    }

    private fun parseExtInf(line: String): Map<String, String> {
        val result = mutableMapOf<String, String>()

        // Extract attributes (key="value" pairs)
        val attributeRegex = Regex("""([\w-]+)="([^"]*?)"""")
        attributeRegex.findAll(line).forEach { match ->
            result[match.groupValues[1].lowercase()] = match.groupValues[2]
        }

        // Extract channel name (after the last comma)
        val commaIndex = line.lastIndexOf(',')
        if (commaIndex != -1 && commaIndex < line.length - 1) {
            result["name"] = line.substring(commaIndex + 1).trim()
        }

        return result
    }
}
