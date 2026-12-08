package com.aivle.bookapp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class WebpImageTest {

    @TempDir
    Path tempDir;

    @Test
    void webpReadWriteTest() throws Exception {

        // 테스트 이미지 생성
        BufferedImage image = new BufferedImage(
                320, 480, BufferedImage.TYPE_INT_RGB
        );

        // WebP 이미지 저장
        Path output = tempDir.resolve("thumbnail.webp");
        boolean saved = ImageIO.write(image, "webp", output.toFile());

        assertThat(saved).isTrue();
        assertThat(output.toFile()).exists();

        // 저장된 WebP 이미지 읽기
        BufferedImage loaded = ImageIO.read(output.toFile());

        assertThat(loaded).isNotNull();
        assertThat(loaded.getWidth()).isEqualTo(320);
        assertThat(loaded.getHeight()).isEqualTo(480);
    }
}