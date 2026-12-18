package com.mancave.barberhub.barbers.domainclientlayer.media;

import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Shared checks for uploaded shop images; never trust the original filename. */
public record ValidatedImage(byte[] bytes, String contentType, String extension) {

    public static final int MAX_BYTES = 2 * 1024 * 1024;

    public static ValidatedImage from(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new InvalidInputException("error.image.size");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new InvalidInputException("error.image.invalid");
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new InvalidInputException("error.image.size");
        }
        String type = file.getContentType();
        if ("image/jpeg".equals(type) && starts(bytes, 0, 0xff, 0xd8, 0xff) && hasDimensions(bytes)) {
            return new ValidatedImage(bytes, type, "jpg");
        }
        if ("image/png".equals(type) && starts(bytes, 0, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
                && hasDimensions(bytes)) {
            return new ValidatedImage(bytes, type, "png");
        }
        if ("image/webp".equals(type) && isWebp(bytes)) {
            return new ValidatedImage(bytes, type, "webp");
        }
        throw new InvalidInputException("error.image.invalid");
    }

    private static boolean starts(byte[] bytes, int offset, int... signature) {
        if (bytes.length < offset + signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if (Byte.toUnsignedInt(bytes[offset + i]) != signature[i]) return false;
        }
        return true;
    }


    private static boolean hasDimensions(byte[] bytes) {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return false;
            var reader = readers.next();
            try {
                reader.setInput(input);
                return reader.getWidth(0) > 0 && reader.getHeight(0) > 0;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }

    private static boolean isWebp(byte[] bytes) {
        if (bytes.length < 20 || !starts(bytes, 0, 'R', 'I', 'F', 'F')
                || !starts(bytes, 8, 'W', 'E', 'B', 'P')) return false;
        long riffSize = unsignedLittleEndian(bytes, 4);
        long chunkSize = unsignedLittleEndian(bytes, 16);
        String chunk = new String(bytes, 12, 4, StandardCharsets.US_ASCII);
        return riffSize == bytes.length - 8L && chunkSize > 0
                && chunkSize + (chunkSize % 2) <= bytes.length - 20L
                && ("VP8 ".equals(chunk) || "VP8L".equals(chunk) || "VP8X".equals(chunk));
    }

    private static long unsignedLittleEndian(byte[] bytes, int offset) {
        return Byte.toUnsignedLong(bytes[offset]) | (Byte.toUnsignedLong(bytes[offset + 1]) << 8)
                | (Byte.toUnsignedLong(bytes[offset + 2]) << 16) | (Byte.toUnsignedLong(bytes[offset + 3]) << 24);
    }
}
