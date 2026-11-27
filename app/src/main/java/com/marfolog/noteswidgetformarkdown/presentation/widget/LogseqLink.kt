package com.marfolog.noteswidgetformarkdown.presentation.widget

import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Logseq (the file based version) cannot be handed a file: it opens pages by graph and title,
 * `logseq://graph/<graph>?page=<title>`. A graph is a folder with `journals/` and `pages/` inside,
 * and the widget is pointed at one of those two, so the graph is the folder above it.
 *
 * Everything here works on document ids (`primary:Documents/Logseq/journals/2026_11_11.md`), which
 * both the picked folder and every note uri carry, so it stays free of Android and testable.
 */
internal object LogseqLink {

    const val PACKAGE = "com.logseq.app"

    enum class Kind { Journals, Pages }

    data class Place(val graph: String, val kind: Kind)

    /** The document id inside a `content://…/document/<id>` uri, decoded; null for any other uri. */
    fun documentIdOf(documentUri: String): String? =
        documentUri.substringAfterLast("/document/", "").takeIf { it.isNotEmpty() }?.let(::percentDecode)

    /** Where the file at [documentId] sits in a graph, or null when its folder is not journals or pages. */
    fun placeOfFile(documentId: String): Place? = placeOfFolder(documentId.substringBeforeLast('/', ""))

    /** The graph a picked folder belongs to, or null when the folder is not a graph's journals or pages. */
    fun placeOfFolder(folderDocumentId: String): Place? {
        val path = folderDocumentId.substringAfter(':').trimEnd('/')
        val parts = path.split('/').filter { it.isNotEmpty() }
        if (parts.size < 2) return null
        val kind = when (parts.last()) {
            "journals" -> Kind.Journals
            "pages" -> Kind.Pages
            else -> return null
        }
        return Place(parts[parts.size - 2], kind)
    }

    /**
     * The page title Logseq knows a file by. A journal file is named by its date (`2026_11_11.md`)
     * while its page is titled by Logseq's default format, "Nov 11th, 2026". A page file is its title,
     * with `/` written as `___` and other unsafe characters percent-encoded.
     *
     * A graph with its own `:journal/page-title-format` would need that read from `logseq/config.edn`,
     * which sits outside the folder the app may read. Such a journal opens as an empty page instead.
     */
    fun pageTitle(fileName: String, kind: Kind): String {
        val base = fileName.removeSuffix(".md").removeSuffix(".markdown")
        return when (kind) {
            Kind.Journals -> journalDate(base)?.let(::journalTitle) ?: base
            Kind.Pages -> percentDecode(base.replace("___", "/"))
        }
    }

    fun journalDate(base: String): LocalDate? =
        runCatching { LocalDate.parse(base, FILE_DATE) }.getOrNull()

    /** Logseq's default journal title: "Nov 11th, 2026". Always English, as Logseq writes it. */
    fun journalTitle(date: LocalDate): String {
        val day = date.dayOfMonth
        val suffix = when {
            day in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        return "${date.format(MONTH)} $day$suffix, ${date.year}"
    }

    fun deepLink(graph: String, page: String): String =
        "logseq://graph/${encode(graph)}?page=${encode(page)}"

    /** Logseq 2 keeps its notes in a database inside the app, not in files the widget could read. */
    fun isDatabaseVersion(versionName: String?): Boolean =
        versionName?.substringBefore('.')?.toIntOrNull()?.let { it >= 2 } ?: false

    private fun encode(text: String): String = URLEncoder.encode(text, Charsets.UTF_8.name()).replace("+", "%20")

    /** Only `%XX`; a literal `+` in a file name stays a plus, unlike with form decoding. */
    fun percentDecode(text: String): String {
        if ('%' !in text) return text
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val hex = if (c == '%' && i + 2 <= text.lastIndex) hexByte(text[i + 1], text[i + 2]) else -1
            if (hex >= 0) {
                out.write(hex)
                i += 3
            } else {
                out.write(c.toString().toByteArray(Charsets.UTF_8))
                i++
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /** Both digits must be hex: `toIntOrNull(16)` on "+1" or "-1" would pass as a sign. */
    private fun hexByte(high: Char, low: Char): Int {
        val h = Character.digit(high, 16)
        val l = Character.digit(low, 16)
        return if (h < 0 || l < 0) -1 else h * 16 + l
    }

    private val FILE_DATE = DateTimeFormatter.ofPattern("yyyy_MM_dd")
    private val MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
}
