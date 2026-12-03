package com.readawake.reader.engine.epub

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

object EpubParser {

    private data class ManifestItem(
        val id: String,
        val resolvedHref: String,
        val mediaType: String,
        val properties: String
    )

    private data class RawTocNode(
        val title: String,
        val resolvedHref: String,
        val depth: Int
    )

    private data class OpfPackageData(
        val title: String,
        val author: String,
        val opfDir: String,
        val manifestById: Map<String, ManifestItem>,
        val spineIdRefs: List<String>,
        val ncxId: String?
    )

    fun parseMetadata(file: File, fallbackTitle: String = "Untitled EPUB"): EpubMetadataSummary {
        ZipFile(file).use { zip ->
            val entries = indexEntries(zip)
            val opfPath = findOpfPath(zip, entries)
            val opfData = parseOpf(zip, entries, opfPath, fallbackTitle)
            val spineCount = opfData.spineIdRefs.count { opfData.manifestById[it] != null }
            return EpubMetadataSummary(
                title = opfData.title,
                author = opfData.author,
                chapterCount = spineCount.coerceAtLeast(1)
            )
        }
    }

    fun parse(file: File, fallbackTitle: String = "Untitled EPUB"): EpubBook {
        ZipFile(file).use { zip ->
            val entries = indexEntries(zip)
            val opfPath = findOpfPath(zip, entries)
            val opfData = parseOpf(zip, entries, opfPath, fallbackTitle)

            val spineItems = opfData.spineIdRefs.mapNotNull { idRef ->
                opfData.manifestById[idRef]
            }

            val tocRawNodes = parseToc(zip, entries, opfData)
            val tocByHref = mutableMapOf<String, String>()
            for (node in tocRawNodes) {
                if (node.resolvedHref.isNotBlank() && node.title.isNotBlank()) {
                    tocByHref.putIfAbsent(node.resolvedHref.lowercase(), node.title)
                }
            }

            val chapters = mutableListOf<EpubChapter>()
            val hrefToChapterIndex = mutableMapOf<String, Int>()

            spineItems.forEachIndexed { index, item ->
                val rawHtml = readEntryText(zip, entries, item.resolvedHref).orEmpty()
                val parsed = EpubHtmlParser.parse(rawHtml)
                val tocTitle = tocByHref[item.resolvedHref.lowercase()]
                val chapterTitle = tocTitle
                    ?: parsed.firstHeading?.takeIf { it.isNotBlank() }
                    ?: parsed.documentTitle?.takeIf {
                        it.isNotBlank() && !it.equals(opfData.title, ignoreCase = true)
                    }
                    ?: "Chapter ${index + 1}"

                val blocks = if (parsed.blocks.isNotEmpty()) {
                    parsed.blocks
                } else {
                    listOf(
                        EpubBlock.Paragraph(
                            listOf(EpubInlineRun("(This section has no readable text content.)"))
                        )
                    )
                }

                chapters.add(
                    EpubChapter(
                        index = index,
                        id = item.id,
                        href = item.resolvedHref,
                        title = chapterTitle,
                        blocks = blocks
                    )
                )
                hrefToChapterIndex[item.resolvedHref.lowercase()] = index
            }

            val resolvedToc = tocRawNodes.mapNotNull { node ->
                val chapterIndex = hrefToChapterIndex[node.resolvedHref.lowercase()] ?: return@mapNotNull null
                EpubTocItem(
                    title = node.title,
                    href = node.resolvedHref,
                    chapterIndex = chapterIndex,
                    depth = node.depth
                )
            }

            val finalToc = resolvedToc.ifEmpty {
                chapters.map { chapter ->
                    EpubTocItem(
                        title = chapter.title,
                        href = chapter.href,
                        chapterIndex = chapter.index,
                        depth = 0
                    )
                }
            }

            return EpubBook(
                title = opfData.title,
                author = opfData.author,
                chapters = chapters,
                tableOfContents = finalToc
            )
        }
    }

    private fun indexEntries(zip: ZipFile): Map<String, ZipEntry> {
        val map = LinkedHashMap<String, ZipEntry>()
        val enumEntries = zip.entries()
        while (enumEntries.hasMoreElements()) {
            val entry = enumEntries.nextElement()
            if (!entry.isDirectory) {
                map[entry.name.lowercase()] = entry
            }
        }
        return map
    }

    private fun findOpfPath(zip: ZipFile, entries: Map<String, ZipEntry>): String {
        val containerBytes = readEntryBytes(zip, entries, "META-INF/container.xml")
        if (containerBytes != null) {
            val doc = parseXml(containerBytes)
            if (doc != null) {
                val rootfiles = elementsByLocalName(doc.documentElement, "rootfile")
                for (el in rootfiles) {
                    val fullPath = el.getAttribute("full-path").trim()
                    if (fullPath.isNotEmpty()) {
                        return normalizePath(decodeHref(fullPath))
                    }
                }
            }
        }

        // Fallback: search for any .opf file inside archive
        val fallbackOpf = entries.values.firstOrNull { it.name.endsWith(".opf", ignoreCase = true) }
        return fallbackOpf?.name ?: throw IllegalStateException("Invalid EPUB: missing OPF package file")
    }

    private fun parseOpf(
        zip: ZipFile,
        entries: Map<String, ZipEntry>,
        opfPath: String,
        fallbackTitle: String
    ): OpfPackageData {
        val opfBytes = readEntryBytes(zip, entries, opfPath)
            ?: throw IllegalStateException("Invalid EPUB: cannot read OPF at $opfPath")
        val doc = parseXml(opfBytes)
            ?: throw IllegalStateException("Invalid EPUB: malformed OPF XML")
        val root = doc.documentElement
        val opfDir = opfPath.substringBeforeLast('/', "")

        val title = elementsByLocalName(root, "title")
            .firstOrNull { !it.textContent.isNullOrBlank() }
            ?.textContent?.trim()
            ?: fallbackTitle

        val creators = elementsByLocalName(root, "creator")
            .mapNotNull { it.textContent?.trim()?.takeIf { text -> text.isNotEmpty() } }
            .distinct()
        val author = creators.joinToString(", ")

        val manifestById = LinkedHashMap<String, ManifestItem>()
        for (itemEl in elementsByLocalName(root, "item")) {
            val id = itemEl.getAttribute("id").trim()
            val href = itemEl.getAttribute("href").trim()
            val mediaType = itemEl.getAttribute("media-type").trim()
            val properties = itemEl.getAttribute("properties").trim()
            if (id.isNotEmpty() && href.isNotEmpty()) {
                val resolved = resolveZipPath(opfDir, href)
                manifestById[id] = ManifestItem(id, resolved, mediaType, properties)
            }
        }

        val spineEl = elementsByLocalName(root, "spine").firstOrNull()
        val ncxId = spineEl?.getAttribute("toc")?.trim()?.takeIf { it.isNotEmpty() }

        val allItemRefs = elementsByLocalName(root, "itemref")
        val linearRefs = allItemRefs
            .filter { !it.getAttribute("linear").equals("no", ignoreCase = true) }
            .mapNotNull { it.getAttribute("idref").trim().takeIf { ref -> ref.isNotEmpty() } }

        val spineIdRefs = linearRefs.ifEmpty {
            allItemRefs.mapNotNull { it.getAttribute("idref").trim().takeIf { ref -> ref.isNotEmpty() } }
        }

        return OpfPackageData(
            title = title,
            author = author,
            opfDir = opfDir,
            manifestById = manifestById,
            spineIdRefs = spineIdRefs,
            ncxId = ncxId
        )
    }

    private fun parseToc(
        zip: ZipFile,
        entries: Map<String, ZipEntry>,
        opfData: OpfPackageData
    ): List<RawTocNode> {
        // 1. Try EPUB 3 Nav document
        val navItem = opfData.manifestById.values.firstOrNull { item ->
            item.properties.split(Regex("\\s+")).any { it.equals("nav", ignoreCase = true) }
        }
        if (navItem != null) {
            val navNodes = parseNavDocument(zip, entries, navItem.resolvedHref)
            if (navNodes.isNotEmpty()) return navNodes
        }

        // 2. Fallback to EPUB 2 NCX document
        val ncxItem = opfData.ncxId?.let { opfData.manifestById[it] }
            ?: opfData.manifestById.values.firstOrNull {
                it.mediaType.equals("application/x-dtbncx+xml", ignoreCase = true)
            }
        if (ncxItem != null) {
            val ncxNodes = parseNcxDocument(zip, entries, ncxItem.resolvedHref)
            if (ncxNodes.isNotEmpty()) return ncxNodes
        }

        return emptyList()
    }

    private fun parseNavDocument(
        zip: ZipFile,
        entries: Map<String, ZipEntry>,
        navPath: String
    ): List<RawTocNode> {
        val bytes = readEntryBytes(zip, entries, navPath) ?: return emptyList()
        val doc = parseXml(bytes) ?: return emptyList()
        val navDir = navPath.substringBeforeLast('/', "")

        val navElements = elementsByLocalName(doc.documentElement, "nav")
        val tocNav = navElements.firstOrNull { nav ->
            val epubType = nav.getAttribute("epub:type").ifBlank {
                nav.getAttributeNS("http://www.idpf.org/2007/ops", "type")
            }
            epubType.split(Regex("\\s+")).any { it.equals("toc", ignoreCase = true) }
        } ?: navElements.firstOrNull() ?: return emptyList()

        val rootOl = directChildElements(tocNav, "ol").firstOrNull() ?: return emptyList()
        val results = mutableListOf<RawTocNode>()
        collectNavList(rootOl, navDir, depth = 0, results)
        return results
    }

    private fun collectNavList(
        olElement: Element,
        navDir: String,
        depth: Int,
        out: MutableList<RawTocNode>
    ) {
        for (li in directChildElements(olElement, "li")) {
            val anchor = directChildElements(li, "a").firstOrNull()
                ?: elementsByLocalName(li, "a").firstOrNull()
            if (anchor != null) {
                val href = anchor.getAttribute("href").trim()
                val title = anchor.textContent?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
                if (title.isNotEmpty() && href.isNotEmpty()) {
                    out.add(RawTocNode(title, resolveZipPath(navDir, href), depth))
                }
            }
            for (nestedOl in directChildElements(li, "ol")) {
                collectNavList(nestedOl, navDir, depth + 1, out)
            }
        }
    }

    private fun parseNcxDocument(
        zip: ZipFile,
        entries: Map<String, ZipEntry>,
        ncxPath: String
    ): List<RawTocNode> {
        val bytes = readEntryBytes(zip, entries, ncxPath) ?: return emptyList()
        val doc = parseXml(bytes) ?: return emptyList()
        val ncxDir = ncxPath.substringBeforeLast('/', "")
        val navMap = elementsByLocalName(doc.documentElement, "navMap").firstOrNull() ?: return emptyList()
        val results = mutableListOf<RawTocNode>()
        collectNcxNavPoints(navMap, ncxDir, depth = 0, results)
        return results
    }

    private fun collectNcxNavPoints(
        parent: Element,
        ncxDir: String,
        depth: Int,
        out: MutableList<RawTocNode>
    ) {
        for (navPoint in directChildElements(parent, "navPoint")) {
            val labelEl = directChildElements(navPoint, "navLabel").firstOrNull()
            val textEl = labelEl?.let { directChildElements(it, "text").firstOrNull() }
            val title = textEl?.textContent?.trim()?.replace(Regex("\\s+"), " ").orEmpty()

            val contentEl = directChildElements(navPoint, "content").firstOrNull()
            val src = contentEl?.getAttribute("src")?.trim().orEmpty()

            if (title.isNotEmpty() && src.isNotEmpty()) {
                out.add(RawTocNode(title, resolveZipPath(ncxDir, src), depth))
            }
            collectNcxNavPoints(navPoint, ncxDir, depth + 1, out)
        }
    }

    private fun parseXml(bytes: ByteArray): Document? {
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            factory.newDocumentBuilder().parse(bytes.inputStream())
        }.getOrNull()
    }

    private fun elementsByLocalName(root: Element, localName: String): List<Element> {
        val result = mutableListOf<Element>()
        fun walk(node: Node) {
            val children = node.childNodes
            for (i in 0 until children.length) {
                val child = children.item(i)
                if (child is Element) {
                    val name = child.localName ?: child.tagName.substringAfter(':')
                    if (name.equals(localName, ignoreCase = true)) {
                        result.add(child)
                    }
                    walk(child)
                }
            }
        }
        walk(root)
        return result
    }

    private fun directChildElements(parent: Element, localName: String): List<Element> {
        val result = mutableListOf<Element>()
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child is Element) {
                val name = child.localName ?: child.tagName.substringAfter(':')
                if (name.equals(localName, ignoreCase = true)) {
                    result.add(child)
                }
            }
        }
        return result
    }

    private fun readEntryText(zip: ZipFile, entries: Map<String, ZipEntry>, path: String): String? {
        val bytes = readEntryBytes(zip, entries, path) ?: return null
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun readEntryBytes(zip: ZipFile, entries: Map<String, ZipEntry>, path: String): ByteArray? {
        val normalized = normalizePath(path)
        val entry = zip.getEntry(normalized) ?: entries[normalized.lowercase()] ?: return null
        return zip.getInputStream(entry).use { readAllBytes(it) }
    }

    private fun readAllBytes(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    internal fun resolveZipPath(baseDir: String, relativeHref: String): String {
        val noFragment = relativeHref.substringBefore('#').substringBefore('?')
        val decoded = decodeHref(noFragment).replace('\\', '/')
        val combined = if (decoded.startsWith("/") || baseDir.isEmpty()) {
            decoded.removePrefix("/")
        } else {
            "${baseDir.trimEnd('/')}/$decoded"
        }
        return normalizePath(combined)
    }

    private fun normalizePath(path: String): String {
        val parts = ArrayDeque<String>()
        for (segment in path.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(segment)
            }
        }
        return parts.joinToString("/")
    }

    private fun decodeHref(href: String): String {
        if (!href.contains('%')) return href
        val out = ByteArrayOutputStream(href.length)
        var i = 0
        while (i < href.length) {
            val ch = href[i]
            if (ch == '%' && i + 2 < href.length) {
                val hex = href.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.write(hex)
                    i += 3
                    continue
                }
            }
            val bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
            out.write(bytes)
            i++
        }
        return String(out.toByteArray(), StandardCharsets.UTF_8)
    }
}
