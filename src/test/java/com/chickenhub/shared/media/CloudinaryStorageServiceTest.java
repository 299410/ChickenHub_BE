package com.chickenhub.shared.media;

import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudinaryStorageServiceTest {

    @Test
    void uploadImage_shouldRejectEmptyFile() {
        CloudinaryStorageService service = new CloudinaryStorageService("cloud", "key", "secret");
        MockMultipartFile emptyFile = new MockMultipartFile("file", "dish.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> service.uploadImage(emptyFile, "chickenhub/products"))
                .isInstanceOf(BaseException.class)
                .satisfies(ex -> assertThat(((BaseException) ex).getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST));
    }

    @Test
    void uploadImage_shouldRejectOversizedFile() {
        CloudinaryStorageService service = new CloudinaryStorageService("cloud", "key", "secret");
        byte[] oversized = new byte[(int) CloudinaryStorageService.MAX_FILE_SIZE_BYTES + 1];
        MockMultipartFile file = new MockMultipartFile("file", "huge.png", "image/png", oversized);

        assertThatThrownBy(() -> service.uploadImage(file, "chickenhub/products"))
                .isInstanceOf(BaseException.class)
                .hasMessageContaining("5MB")
                .satisfies(ex -> assertThat(((BaseException) ex).getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST));
    }

    @Test
    void uploadImage_shouldRejectUnsupportedContentType() {
        CloudinaryStorageService service = new CloudinaryStorageService("cloud", "key", "secret");
        MockMultipartFile pdf = new MockMultipartFile("file", "menu.pdf", "application/pdf", "pdf-bytes".getBytes());

        assertThatThrownBy(() -> service.uploadImage(pdf, "chickenhub/products"))
                .isInstanceOf(BaseException.class)
                .hasMessageContaining("JPG, PNG hoặc WebP")
                .satisfies(ex -> assertThat(((BaseException) ex).getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST));
    }

    @Test
    void uploadImage_shouldFailClearlyWhenCredentialsMissing() {
        CloudinaryStorageService service = new CloudinaryStorageService("", "", "");
        MockMultipartFile validFile = new MockMultipartFile("file", "chicken.webp", "image/webp", "fake-webp".getBytes());

        assertThatThrownBy(() -> service.uploadImage(validFile, "chickenhub/products"))
                .isInstanceOf(BaseException.class)
                .hasMessageContaining("CLOUDINARY_CLOUD_NAME")
                .satisfies(ex -> assertThat(((BaseException) ex).getErrorCode()).isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR));
    }
}
