package com.mancave.barberhub.barbers.domainclientlayer.media;

import com.mancave.barberhub.barbers.utils.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ValidatedImageTest {
    @Test
    void acceptsAllThreeSupportedFormats() throws IOException {
        assertThat(ValidatedImage.from(png()).extension()).isEqualTo("png");
        assertThat(ValidatedImage.from(image("jpeg")).extension()).isEqualTo("jpg");
        byte[] webp = Base64.getDecoder().decode("UklGRjoAAABXRUJQVlA4IC4AAACwAQCdASoCAAIAAUAmJaACdLoABDAAAP7yIl+hRsomKf/1wH/zgP/nAfysAAAA");
        assertThat(ValidatedImage.from(new MockMultipartFile("file", "image.webp", "image/webp", webp)).extension())
                .isEqualTo("webp");
    }

    @Test
    void rejectsUnsupportedSpoofedEmptyAndOversizedFiles() throws IOException {
        var text = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1});
        var spoof = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2, 3});
        var truncated = new MockMultipartFile("file", "a.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});
        var mismatched = new MockMultipartFile("file", "a.jpg", "image/jpeg", png().getBytes());
        var empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        var oversized = new MockMultipartFile("file", "a.png", "image/png", new byte[ValidatedImage.MAX_BYTES + 1]);
        for (var invalid : new MockMultipartFile[]{text, spoof, truncated, mismatched, empty, oversized}) {
            assertThatThrownBy(() -> ValidatedImage.from(invalid)).isInstanceOf(InvalidInputException.class);
        }
    }

    public static MockMultipartFile png() throws IOException {
        return image("png");
    }

    private static MockMultipartFile image(String type) throws IOException {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), type, output);
        return new MockMultipartFile("file", "photo." + type, "image/" + type, output.toByteArray());
    }
}
