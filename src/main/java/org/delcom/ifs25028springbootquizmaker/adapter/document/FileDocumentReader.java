package org.delcom.ifs25028springbootquizmaker.adapter.document;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.delcom.ifs25028springbootquizmaker.domain.exception.EmptyDocumentException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.FileTooLargeException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.UnsupportedFileException;
import org.delcom.ifs25028springbootquizmaker.domain.service.DocumentReader;
import org.delcom.ifs25028springbootquizmaker.domain.service.PageText;

/**
 * Membaca teks dari PDF (per halaman) dan PPTX (per slide).
 * PPTX adalah file zip berisi XML; teks slide ada di elemen <a:t>.
 */
public class FileDocumentReader implements DocumentReader {

    public static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    /** Batas baca per file XML slide, supaya file zip yang aneh tidak menghabiskan memori. */
    private static final int MAX_SLIDE_XML_BYTES = 5 * 1024 * 1024;
    private static final Pattern SLIDE_ENTRY = Pattern.compile("ppt/slides/slide(\\d{1,4})\\.xml");

    @Override
    public List<PageText> read(String fileName, byte[] content)
            throws UnsupportedFileException, EmptyDocumentException, FileTooLargeException {
        if (content == null || content.length == 0) {
            throw new EmptyDocumentException("File kosong");
        }
        if (content.length > MAX_FILE_BYTES) {
            throw new FileTooLargeException("Ukuran file maksimal 10 MB");
        }
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);

        List<PageText> pages;
        if (name.endsWith(".pdf")) {
            pages = readPdf(content);
        } else if (name.endsWith(".pptx")) {
            pages = readPptx(content);
        } else {
            throw new UnsupportedFileException("Format file tidak didukung. Gunakan PDF atau PPTX");
        }

        if (pages.isEmpty()) {
            throw new EmptyDocumentException(
                    "Tidak ada teks yang bisa dibaca. File hasil scan/berisi gambar saja tidak didukung");
        }
        return pages;
    }

    private List<PageText> readPdf(byte[] content) throws UnsupportedFileException {
        try (PDDocument document = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<PageText> pages = new ArrayList<>();
            for (int number = 1; number <= document.getNumberOfPages(); number++) {
                stripper.setStartPage(number);
                stripper.setEndPage(number);
                String text = stripper.getText(document).strip();
                if (!text.isEmpty()) {
                    pages.add(new PageText(number, "Halaman " + number, text));
                }
            }
            return pages;
        } catch (IOException e) {
            throw new UnsupportedFileException("PDF rusak, dikunci password, atau tidak bisa dibaca");
        }
    }

    private List<PageText> readPptx(byte[] content) throws UnsupportedFileException {
        // TreeMap: slide diurutkan menurut nomor file (slide2 sebelum slide10)
        Map<Integer, String> slides = new TreeMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Matcher matcher = SLIDE_ENTRY.matcher(entry.getName());
                if (matcher.matches()) {
                    byte[] xml = zip.readNBytes(MAX_SLIDE_XML_BYTES);
                    slides.put(Integer.parseInt(matcher.group(1)), extractText(xml));
                }
            }
        } catch (IOException | XMLStreamException e) {
            throw new UnsupportedFileException("PPTX rusak atau tidak bisa dibaca");
        }

        List<PageText> pages = new ArrayList<>();
        for (Map.Entry<Integer, String> slide : slides.entrySet()) {
            String text = slide.getValue().strip();
            if (!text.isEmpty()) {
                pages.add(new PageText(slide.getKey(), "Slide " + slide.getKey(), text));
            }
        }
        return pages;
    }

    private String extractText(byte[] xml) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        // matikan DTD dan entitas eksternal (pencegahan XXE)
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

        XMLStreamReader reader = factory.createXMLStreamReader(new ByteArrayInputStream(xml));
        StringBuilder text = new StringBuilder();
        try {
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && "t".equals(reader.getLocalName())) {
                    text.append(reader.getElementText()).append(' ');
                }
            }
        } finally {
            reader.close();
        }
        return text.toString();
    }
}