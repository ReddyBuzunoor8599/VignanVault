package edu.vignan.vignanvault.files;

import edu.vignan.vignanvault.common.exception.ApiException;
import edu.vignan.vignanvault.files.validation.FileValidationProperties;
import edu.vignan.vignanvault.files.validation.FileValidationService;
import edu.vignan.vignanvault.files.validation.ValidatedFile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileValidationServiceTest {

    private FileValidationService validationService;

    @BeforeEach
    void setUp() {
        FileValidationProperties props = new FileValidationProperties();
        props.setMaxSizeBytes(1024L * 1024L); // 1 MB for unit test
        validationService = new FileValidationService(props);
    }

    @Test
    void validPdfUpload_succeedsAndCleansTempFileOnClose() {
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF"
                .getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile(
                "file", "ComputerNetworks.pdf", "application/pdf", pdfBytes);

        Path stagedPath;
        try (ValidatedFile result = validationService.validate(file)) {
            assertEquals("ComputerNetworks.pdf", result.sanitizedFilename());
            assertEquals("application/pdf", result.mimeType());
            assertEquals(pdfBytes.length, result.sizeBytes());
            assertNotNull(result.sha256Checksum());
            stagedPath = result.tempFile();
            assertTrue(Files.exists(stagedPath));
        }
        assertFalse(Files.exists(stagedPath));
    }

    @Test
    void validDocxUpload_succeeds() throws IOException {
        byte[] docxBytes = createMinimalOoxmlZip("word/document.xml");
        MockMultipartFile file = new MockMultipartFile(
                "file", "Syllabus.docx", "application/octet-stream", docxBytes);

        try (ValidatedFile result = validationService.validate(file)) {
            assertEquals("Syllabus.docx", result.sanitizedFilename());
            assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", result.mimeType());
        }
    }

    @Test
    void largeStreamedUpload_withinLimit_succeedsWithoutHeapRetainAndCleansUp() {
        FileValidationProperties largeProps = new FileValidationProperties();
        largeProps.setMaxSizeBytes(5L * 1024L * 1024L);
        FileValidationService largeValidator = new FileValidationService(largeProps);

        byte[] largePdf = new byte[2 * 1024 * 1024];
        largePdf[0] = '%';
        largePdf[1] = 'P';
        largePdf[2] = 'D';
        largePdf[3] = 'F';
        largePdf[4] = '-';
        MockMultipartFile file = new MockMultipartFile(
                "file", "LargeLecture.pdf", "application/pdf", largePdf);

        Path staged;
        try (ValidatedFile result = largeValidator.validate(file)) {
            assertEquals(2L * 1024L * 1024L, result.sizeBytes());
            assertEquals("application/pdf", result.mimeType());
            staged = result.tempFile();
            assertTrue(Files.exists(staged));
        }
        assertFalse(Files.exists(staged));
    }

    @Test
    void mimeSpoofing_htmlDisguisedAsPdf_rejected() {
        byte[] htmlBytes = "<html><body><script>alert('xss')</script></body></html>"
                .getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.pdf", "application/pdf", htmlBytes);

        ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getStatus());
    }

    @Test
    void mimeSpoofing_executableDisguisedAsPdf_rejected() {
        byte[] exeBytes = new byte[] {'M', 'Z', (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00};
        MockMultipartFile file = new MockMultipartFile(
                "file", "lecture.pdf", "application/pdf", exeBytes);

        ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getStatus());
    }

    @Test
    void unsupportedFormat_plainZip_rejected() throws IOException {
        byte[] zipBytes = createMinimalOoxmlZip("random/file.txt");
        MockMultipartFile file = new MockMultipartFile(
                "file", "archive.zip", "application/zip", zipBytes);

        ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getStatus());
    }

    @Test
    void oversizedFile_rejected() {
        byte[] oversized = new byte[1024 * 1024 + 10];
        oversized[0] = '%';
        oversized[1] = 'P';
        oversized[2] = 'D';
        oversized[3] = 'F';
        MockMultipartFile file = new MockMultipartFile(
                "file", "huge.pdf", "application/pdf", oversized);

        ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, ex.getStatus());
    }

    @Test
    void dangerousExtensions_rejected() {
        for (String name : new String[] {"run.exe", "page.html", "vector.svg", "script.sh", "app.js"}) {
            MockMultipartFile file = new MockMultipartFile(
                    "file", name, "text/plain", "echo hello".getBytes(StandardCharsets.UTF_8));
            ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        }
    }

    @Test
    void filenameTraversalAttempts_rejected() {
        byte[] pdfBytes = "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        for (String badName : new String[] {"../secret.pdf", "dir/file.pdf", "dir\\file.pdf", "a..b.pdf"}) {
            MockMultipartFile file = new MockMultipartFile("file", badName, "application/pdf", pdfBytes);
            ApiException ex = assertThrows(ApiException.class, () -> validationService.validate(file));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        }
    }

    private byte[] createMinimalOoxmlZip(String innerEntry) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zos.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry(innerEntry));
            zos.write("<doc/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }
}
