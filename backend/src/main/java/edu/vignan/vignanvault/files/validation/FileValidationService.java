package edu.vignan.vignanvault.files.validation;

import edu.vignan.vignanvault.common.exception.ApiException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.tika.Tika;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileValidationService {

    private static final int STREAM_BUFFER_SIZE = 8192;
    private static final int MAX_OOXML_ENTRIES = 2000;

    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "exe", "bat", "cmd", "sh", "ps1", "js", "mjs", "vbs", "vbe",
            "jar", "war", "ear", "html", "htm", "xhtml", "svg", "php",
            "py", "rb", "pl", "cgi", "dll", "msi", "msp", "com", "scr",
            "hta", "jsp", "jspx", "asp", "aspx", "pif", "reg"
    );

    private static final Set<String> BLOCKED_MIME_TYPES = Set.of(
            "text/html",
            "application/xhtml+xml",
            "image/svg+xml",
            "application/javascript",
            "text/javascript",
            "application/x-javascript",
            "application/x-msdownload",
            "application/x-msdos-program",
            "application/x-executable",
            "application/x-sh",
            "application/x-shellscript",
            "application/x-bat",
            "application/x-elf",
            "application/x-mach-binary",
            "application/java-archive",
            "application/x-php",
            "text/x-php",
            "text/x-python",
            "text/x-shellscript"
    );

    private static final Map<String, Set<String>> ALLOWED_MIME_TO_EXTENSIONS = Map.ofEntries(
            Map.entry("application/pdf", Set.of("pdf")),
            Map.entry("application/msword", Set.of("doc")),
            Map.entry("application/vnd.openxmlformats-officedocument.wordprocessingml.document", Set.of("docx")),
            Map.entry("application/vnd.ms-powerpoint", Set.of("ppt")),
            Map.entry("application/vnd.openxmlformats-officedocument.presentationml.presentation", Set.of("pptx")),
            Map.entry("application/vnd.ms-excel", Set.of("xls")),
            Map.entry("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", Set.of("xlsx")),
            Map.entry("text/plain", Set.of("txt", "md", "csv")),
            Map.entry("text/csv", Set.of("csv")),
            Map.entry("image/png", Set.of("png")),
            Map.entry("image/jpeg", Set.of("jpg", "jpeg")),
            Map.entry("image/webp", Set.of("webp"))
    );

    private static final Map<String, String> OOXML_EXTENSION_TO_MIME = Map.of(
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private static final Map<String, String> OOXML_REQUIRED_DIR = Map.of(
            "docx", "word/",
            "pptx", "ppt/",
            "xlsx", "xl/"
    );

    private final FileValidationProperties properties;
    private final Tika tika = new Tika();

    public FileValidationService(FileValidationProperties properties) {
        this.properties = properties;
    }

    public ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty.");
        }

        if (file.getSize() > properties.getMaxSizeBytes()) {
            throw new ApiException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size exceeds maximum allowed limit of " + properties.getMaxSizeBytes() + " bytes."
            );
        }

        String sanitizedFilename = validateAndSanitizeFilename(file.getOriginalFilename());
        String extension = extractExtension(sanitizedFilename);

        if (DANGEROUS_EXTENSIONS.contains(extension)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "File extension '." + extension + "' is not permitted."
            );
        }

        Path tempFile;
        try {
            tempFile = Files.createTempFile("vignanvault-upload-", ".tmp");
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to stage uploaded file.");
        }

        try {
            StreamResult streamed = streamToTempFileAndHash(file, tempFile, properties.getMaxSizeBytes());
            String resolvedMime = detectAndVerifyMimeType(tempFile, sanitizedFilename, extension);
            return new ValidatedFile(
                    sanitizedFilename,
                    resolvedMime,
                    streamed.sizeBytes(),
                    streamed.sha256Hex(),
                    tempFile
            );
        } catch (RuntimeException ex) {
            deleteTempQuietly(tempFile);
            throw ex;
        }
    }

    public String validateAndSanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Filename is required.");
        }

        if (rawFilename.contains("..")
                || rawFilename.contains("/")
                || rawFilename.contains("\\")
                || rawFilename.indexOf('\0') >= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid filename: path traversal characters are not allowed.");
        }

        String trimmed = rawFilename.trim();
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isISOControl(trimmed.charAt(i))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid filename: control characters are not allowed.");
            }
        }

        if (trimmed.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Filename must not exceed 255 characters.");
        }

        int dotIndex = trimmed.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == trimmed.length() - 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Filename must include a valid file extension.");
        }

        return trimmed;
    }

    private StreamResult streamToTempFileAndHash(MultipartFile file, Path tempFile, long maxBytes) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }

        long totalBytes = 0L;
        byte[] buffer = new byte[STREAM_BUFFER_SIZE];
        try (InputStream in = file.getInputStream();
             OutputStream out = Files.newOutputStream(tempFile)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                totalBytes += read;
                if (totalBytes > maxBytes) {
                    throw new ApiException(
                            HttpStatus.PAYLOAD_TOO_LARGE,
                            "File size exceeds maximum allowed limit of " + maxBytes + " bytes."
                    );
                }
                digest.update(buffer, 0, read);
                out.write(buffer, 0, read);
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded file content.");
        }

        if (totalBytes == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty.");
        }

        return new StreamResult(totalBytes, HexFormat.of().formatHex(digest.digest()));
    }

    private String detectAndVerifyMimeType(Path tempFile, String filename, String extension) {
        String rawMime = detectRawMime(tempFile);
        if (BLOCKED_MIME_TYPES.contains(rawMime)) {
            throw new ApiException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "File content type '" + rawMime + "' is not permitted."
            );
        }

        if (OOXML_EXTENSION_TO_MIME.containsKey(extension)
                && ("application/zip".equals(rawMime)
                || "application/x-tika-ooxml".equals(rawMime)
                || OOXML_EXTENSION_TO_MIME.get(extension).equals(rawMime))) {
            verifyOoxmlContainer(tempFile, extension);
            return OOXML_EXTENSION_TO_MIME.get(extension);
        }

        String mimeWithName = detectMimeWithFilename(tempFile, filename);
        if (BLOCKED_MIME_TYPES.contains(mimeWithName)) {
            throw new ApiException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "File content type '" + mimeWithName + "' is not permitted."
            );
        }

        if (!"application/octet-stream".equals(rawMime)
                && !"text/plain".equals(rawMime)
                && ALLOWED_MIME_TO_EXTENSIONS.containsKey(rawMime)) {
            Set<String> expectedExts = ALLOWED_MIME_TO_EXTENSIONS.get(rawMime);
            if (!expectedExts.contains(extension)) {
                throw new ApiException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "File content (" + rawMime + ") does not match extension '." + extension + "'."
                );
            }
            return rawMime;
        }

        Set<String> allowedExts = ALLOWED_MIME_TO_EXTENSIONS.get(mimeWithName);
        if (allowedExts == null || !allowedExts.contains(extension)) {
            throw new ApiException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Unsupported or mismatched file format (detected: " + rawMime + ")."
            );
        }

        return mimeWithName;
    }

    private String detectRawMime(Path tempFile) {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(tempFile))) {
            return normalizeMime(tika.detect(in));
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to inspect file content.");
        }
    }

    private String detectMimeWithFilename(Path tempFile, String filename) {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(tempFile))) {
            return normalizeMime(tika.detect(in, filename));
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to inspect file content.");
        }
    }

    private void verifyOoxmlContainer(Path tempFile, String extension) {
        String requiredDir = OOXML_REQUIRED_DIR.get(extension);
        boolean hasContentTypes = false;
        boolean hasRequiredDir = false;

        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(Files.newInputStream(tempFile)))) {
            ZipEntry entry;
            int entryCount = 0;
            while ((entry = zis.getNextEntry()) != null && entryCount < MAX_OOXML_ENTRIES) {
                entryCount++;
                String name = entry.getName();
                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                }
                if (name.startsWith(requiredDir)) {
                    hasRequiredDir = true;
                }
                if (hasContentTypes && hasRequiredDir) {
                    return;
                }
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Invalid Office Open XML archive.");
        }

        throw new ApiException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "File content does not match a valid ." + extension + " document."
        );
    }

    private String normalizeMime(String mime) {
        if (mime == null) {
            return "application/octet-stream";
        }
        int semicolon = mime.indexOf(';');
        String base = semicolon >= 0 ? mime.substring(0, semicolon) : mime;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private void deleteTempQuietly(Path tempFile) {
        if (tempFile != null) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Best-effort cleanup on validation failure
            }
        }
    }

    private record StreamResult(long sizeBytes, String sha256Hex) {}
}
