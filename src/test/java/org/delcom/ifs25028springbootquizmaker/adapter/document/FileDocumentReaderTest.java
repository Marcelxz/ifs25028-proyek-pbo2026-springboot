package org.delcom.ifs25028springbootquizmaker.adapter.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EmptyDocumentException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.FileTooLargeException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;
import org.delcom.ifs25028springbootquizmaker.domain.service.PageText;
import org.junit.jupiter.api.Test;

class FileDocumentReaderTest {

    private final FileDocumentReader reader = new FileDocumentReader();

    // ---------- pembantu: membuat PDF dan PPTX kecil di memori ----------

    /** Teks null berarti halaman kosong (tanpa teks). */
    private static byte[] pdf(String... pageTexts) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                if (text != null) {
                    try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                        stream.beginText();
                        stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                        stream.newLineAtOffset(50, 700);
                        stream.showText(text);
                        stream.endText();
                    }
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    private static byte[] zip(Map<String, String> entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static String slideXml(String... texts) {
        StringBuilder xml = new StringBuilder("<p:sld xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" "
                + "xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\"><p:cSld><p:spTree>");
        for (String text : texts) {
            xml.append("<p:sp><p:txBody><a:p><a:r><a:t>").append(text).append("</a:t></a:r></a:p></p:txBody></p:sp>");
        }
        return xml.append("</p:spTree></p:cSld></p:sld>").toString();
    }

    // ---------- validasi umum ----------

    @Test
    void nullOrEmptyContentIsEmptyDocument() {
        assertThrows(EmptyDocumentException.class, () -> reader.read("a.pdf", null));
        assertThrows(EmptyDocumentException.class, () -> reader.read("a.pdf", new byte[0]));
    }

    @Test
    void tooLargeFileIsRejected() {
        byte[] big = new byte[FileDocumentReader.MAX_FILE_BYTES + 1];
        assertThrows(FileTooLargeException.class, () -> reader.read("a.pdf", big));
    }

    @Test
    void unsupportedExtensionOrNullNameIsRejected() {
        byte[] data = {1, 2, 3};
        assertThrows(UnsupportedFileException.class, () -> reader.read("catatan.docx", data));
        assertThrows(UnsupportedFileException.class, () -> reader.read(null, data));
    }

    // ---------- PDF ----------

    @Test
    void readsPdfPagesAndSkipsBlankOnes() throws Exception {
        List<PageText> pages = reader.read("Materi.PDF", pdf("DNS memetakan nama", null, "Resolver rekursif"));

        assertEquals(2, pages.size());
        assertEquals(1, pages.get(0).number());
        assertEquals("Halaman 1", pages.get(0).label());
        assertTrue(pages.get(0).text().contains("DNS memetakan nama"));
        assertEquals(3, pages.get(1).number());
        assertTrue(pages.get(1).text().contains("Resolver rekursif"));
    }

    @Test
    void pdfWithoutAnyTextIsEmptyDocument() throws Exception {
        assertThrows(EmptyDocumentException.class, () -> reader.read("scan.pdf", pdf(null, null)));
    }

    @Test
    void corruptPdfIsUnsupported() {
        byte[] garbage = "ini bukan pdf".getBytes(StandardCharsets.UTF_8);
        assertThrows(UnsupportedFileException.class, () -> reader.read("rusak.pdf", garbage));
    }

    // ---------- PPTX ----------

    @Test
    void readsPptxSlidesInNumericOrderAndSkipsOtherEntries() throws Exception {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("ppt/presentation.xml", "<p:presentation/>");
        entries.put("ppt/slides/slide10.xml", slideXml("Penutup"));
        entries.put("ppt/slides/slide2.xml", slideXml("Judul", "Subjudul"));
        entries.put("ppt/slides/slide3.xml", slideXml());
        byte[] data = zip(entries);

        List<PageText> pages = reader.read("slide.pptx", data);

        assertEquals(2, pages.size());
        assertEquals(2, pages.get(0).number());
        assertEquals("Slide 2", pages.get(0).label());
        assertEquals("Judul Subjudul", pages.get(0).text());
        assertEquals("Slide 10", pages.get(1).label());
        assertEquals("Penutup", pages.get(1).text());
    }

    @Test
    void pptxWithoutTextOrNotAZipIsEmptyDocument() throws Exception {
        byte[] blank = zip(Map.of("ppt/slides/slide1.xml", slideXml()));
        assertThrows(EmptyDocumentException.class, () -> reader.read("kosong.pptx", blank));

        byte[] notZip = "bukan zip".getBytes(StandardCharsets.UTF_8);
        assertThrows(EmptyDocumentException.class, () -> reader.read("palsu.pptx", notZip));
    }

    @Test
    void pptxWithBrokenSlideXmlIsUnsupported() throws Exception {
        byte[] broken = zip(Map.of("ppt/slides/slide1.xml", "<p:sld><rusak"));
        assertThrows(UnsupportedFileException.class, () -> reader.read("rusak.pptx", broken));
    }
}