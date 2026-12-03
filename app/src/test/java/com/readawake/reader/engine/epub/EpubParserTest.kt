package com.readawake.reader.engine.epub

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EpubParserTest {

    @Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    @Test
    fun parseEpub2WithNcxAndFormattedBlocks() {
        val epubFile = createZipFile(
            "sample_v2.epub",
            mapOf(
                "mimetype" to "application/epub+zip",
                "META-INF/container.xml" to """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                """.trimIndent(),
                "OEBPS/content.opf" to """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>Deep Focus Reading</dc:title>
                        <dc:creator>Masud Mesbah</dc:creator>
                      </metadata>
                      <manifest>
                        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
                        <item id="ch1" href="Text/Chapter%201.xhtml" media-type="application/xhtml+xml"/>
                        <item id="ch2" href="Text/ch2.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine toc="ncx">
                        <itemref idref="ch1"/>
                        <itemref idref="ch2"/>
                      </spine>
                    </package>
                """.trimIndent(),
                "OEBPS/toc.ncx" to """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
                      <navMap>
                        <navPoint id="np1" playOrder="1">
                          <navLabel><text>Part One: Foundations</text></navLabel>
                          <content src="Text/Chapter%201.xhtml#start"/>
                          <navPoint id="np2" playOrder="2">
                            <navLabel><text>Section 1.1</text></navLabel>
                            <content src="Text/ch2.xhtml"/>
                          </navPoint>
                        </navPoint>
                      </navMap>
                    </ncx>
                """.trimIndent(),
                "OEBPS/Text/Chapter 1.xhtml" to """
                    <html xmlns="http://www.w3.org/1999/xhtml">
                      <head><title>Ignored Title</title><style>p { color: black; }</style></head>
                      <body>
                        <h1>Opening Remarks</h1>
                        <p>Hello <b>bold</b> and <i>italic</i> &mdash; world&#33;</p>
                        <blockquote>Calm minds read better.</blockquote>
                        <ul><li>First point</li><li>Second point</li></ul>
                      </body>
                    </html>
                """.trimIndent(),
                "OEBPS/Text/ch2.xhtml" to """
                    <html xmlns="http://www.w3.org/1999/xhtml">
                      <body><p>Second chapter &amp; closing thoughts.</p></body>
                    </html>
                """.trimIndent()
            )
        )

        val summary = EpubParser.parseMetadata(epubFile)
        assertEquals("Deep Focus Reading", summary.title)
        assertEquals("Masud Mesbah", summary.author)
        assertEquals(2, summary.chapterCount)

        val book = EpubParser.parse(epubFile)
        assertEquals("Deep Focus Reading", book.title)
        assertEquals("Masud Mesbah", book.author)
        assertEquals(2, book.chapters.size)

        val ch1 = book.chapters[0]
        assertEquals("Part One: Foundations", ch1.title)
        assertTrue(ch1.blocks[0] is EpubBlock.Heading)
        val para = ch1.blocks[1] as EpubBlock.Paragraph
        assertEquals("Hello bold and italic — world!", para.runs.joinToString("") { it.text })
        assertTrue(para.runs.any { it.bold && it.text == "bold" })
        assertTrue(para.runs.any { it.italic && it.text == "italic" })
        assertTrue(ch1.blocks[2] is EpubBlock.Quote)
        assertTrue(ch1.blocks[3] is EpubBlock.ListItem)

        assertEquals(2, book.tableOfContents.size)
        assertEquals(0, book.tableOfContents[0].depth)
        assertEquals(0, book.tableOfContents[0].chapterIndex)
        assertEquals(1, book.tableOfContents[1].depth)
        assertEquals(1, book.tableOfContents[1].chapterIndex)
    }

    @Test
    fun parseEpub3WithNavDocumentToc() {
        val epubFile = createZipFile(
            "sample_v3.epub",
            mapOf(
                "META-INF/container.xml" to """
                    <?xml version="1.0"?>
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="EPUB/package.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                """.trimIndent(),
                "EPUB/package.opf" to """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <package xmlns="http://www.idpf.org/2007/opf" version="3.0">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>EPUB Three Guide</dc:title>
                        <dc:creator>Ada Lovelace</dc:creator>
                      </metadata>
                      <manifest>
                        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                        <item id="c1" href="chapters/one.xhtml" media-type="application/xhtml+xml"/>
                        <item id="c2" href="chapters/two.xhtml" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine>
                        <itemref idref="c1"/>
                        <itemref idref="c2"/>
                      </spine>
                    </package>
                """.trimIndent(),
                "EPUB/nav.xhtml" to """
                    <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
                      <body>
                        <nav epub:type="toc">
                          <ol>
                            <li><a href="chapters/one.xhtml">Introduction</a></li>
                            <li>
                              <a href="chapters/two.xhtml#top">Algorithms</a>
                            </li>
                          </ol>
                        </nav>
                      </body>
                    </html>
                """.trimIndent(),
                "EPUB/chapters/one.xhtml" to "<html><body><p>Chapter one body.</p></body></html>",
                "EPUB/chapters/two.xhtml" to "<html><body><p>Chapter two body.</p></body></html>"
            )
        )

        val book = EpubParser.parse(epubFile)
        assertEquals("EPUB Three Guide", book.title)
        assertEquals("Ada Lovelace", book.author)
        assertEquals(2, book.tableOfContents.size)
        assertEquals("Introduction", book.tableOfContents[0].title)
        assertEquals(0, book.tableOfContents[0].chapterIndex)
        assertEquals("Algorithms", book.tableOfContents[1].title)
        assertEquals(1, book.tableOfContents[1].chapterIndex)
    }

    @Test
    fun parseEpubWithoutTocFallsBackToHeadings() {
        val epubFile = createZipFile(
            "no_toc.epub",
            mapOf(
                "META-INF/container.xml" to """
                    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                      <rootfiles>
                        <rootfile full-path="content.opf" media-type="application/oebps-package+xml"/>
                      </rootfiles>
                    </container>
                """.trimIndent(),
                "content.opf" to """
                    <package xmlns="http://www.idpf.org/2007/opf" version="2.0">
                      <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                        <dc:title>Fallback Book</dc:title>
                      </metadata>
                      <manifest>
                        <item id="p1" href="p1.html" media-type="application/xhtml+xml"/>
                      </manifest>
                      <spine><itemref idref="p1"/></spine>
                    </package>
                """.trimIndent(),
                "p1.html" to "<html><body><h2>Prologue</h2><p>Text here.</p></body></html>"
            )
        )

        val book = EpubParser.parse(epubFile)
        assertEquals(1, book.tableOfContents.size)
        assertEquals("Prologue", book.tableOfContents[0].title)
        assertEquals(0, book.tableOfContents[0].chapterIndex)
    }

    private fun createZipFile(name: String, entries: Map<String, String>): File {
        val file = tempFolder.newFile(name)
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            for ((path, content) in entries) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return file
    }
}
