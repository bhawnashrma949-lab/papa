package com.example.player

import java.net.URLDecoder

data class ParsedTitle(
    val cleanTitle: String,
    val year: Int?,
    val hints: StreamSpecHints,
)

data class StreamSpecHints(
    val is4k: Boolean = false,
    val isDolbyVision: Boolean = false,
    val isHdr10Plus: Boolean = false,
    val isHdr10: Boolean = false,
    val isAtmos: Boolean = false,
    val isTrueHd: Boolean = false,
    val isDdp: Boolean = false,
    val isDtsX: Boolean = false,
)

object TitleParser {

    private val YEAR_REGEX = Regex("\\b(19\\d{2}|20[0-3]\\d)\\b")
    private val RELEASE_JUNK_REGEX = Regex(
        "\\b(2160p|1080p|720p|480p|4K|UHD|REMUX|BluRay|Blu-Ray|BRRip|WEB-DL|WEBRip|HDTV|DV|DoVi|Dolby\\.?Vision|HDR10\\+|HDR10Plus|HDR10|HDR|HLG|SDR|HEVC|H\\.?265|x265|H\\.?264|x264|AV1|10bit|8bit|TrueHD|Atmos|DDP5\\.?1|DD\\+5\\.?1|DDP|EAC3|AC3|DTS-HD|DTS-X|DTS|AAC|FLAC|PROPER|REPACK|IMAX|HYBRID|EXTENDED|UNRATED|DIRECTORS\\.?CUT|DUAL|MULTI|ESub|SUBS|HMAX|NF|AMZN|DSNP|ATVP|MA|RARBG|YIFY|TGx)\\b.*",
        RegexOption.IGNORE_CASE,
    )

    fun parse(rawNameOrUri: String, explicitTitle: String? = null): ParsedTitle {
        val base = if (!explicitTitle.isNullOrBlank()) {
            explicitTitle
        } else {
            extractFileName(rawNameOrUri)
        }

        val hints = StreamSpecHints(
            is4k = base.contains("2160p", true) || base.contains("4k", true) || base.contains("uhd", true),
            isDolbyVision = base.contains("dovi", true) ||
                base.contains("dolby vision", true) ||
                Regex("(?<![A-Za-z])(DV|DoVi)(?![A-Za-z])").containsMatchIn(base),
            isHdr10Plus = base.contains("hdr10+", true) || base.contains("hdr10plus", true),
            isHdr10 = base.contains("hdr10", true) || base.contains("hdr", true),
            isAtmos = base.contains("atmos", true),
            isTrueHd = base.contains("truehd", true),
            isDdp = base.contains("ddp", true) || base.contains("eac3", true) || base.contains("dd+", true),
            isDtsX = base.contains("dts-x", true) || base.contains("dts:x", true) || base.contains("dtsx", true),
        )

        var working = base
            .substringBeforeLast('.', missingDelimiterValue = base)
            .replace(Regex("[._]+"), " ")
            .replace(Regex("\\[.*?]|\\((?!19\\d{2}|20\\d{2}).*?\\)"), " ")
            .trim()

        val yearMatch = YEAR_REGEX.find(working)
        val year = yearMatch?.value?.toIntOrNull()
        if (yearMatch != null && yearMatch.range.first > 1) {
            working = working.substring(0, yearMatch.range.first).trim()
        } else {
            working = RELEASE_JUNK_REGEX.replace(working, "").trim()
        }

        working = working
            .replace(Regex("\\s*-\\s*$"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

        val finalTitle = if (working.length >= 2) {
            working
        } else {
            base.substringBeforeLast('.', base).replace('_', ' ').replace('.', ' ').trim()
                .ifBlank { "Untitled Feature" }
        }

        return ParsedTitle(cleanTitle = finalTitle, year = year, hints = hints)
    }

    private fun extractFileName(raw: String): String {
        val decoded = try {
            URLDecoder.decode(raw, "UTF-8")
        } catch (_: Exception) {
            raw
        }
        return decoded
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('/')
            .substringAfterLast(':')
            .ifBlank { decoded }
    }
}
