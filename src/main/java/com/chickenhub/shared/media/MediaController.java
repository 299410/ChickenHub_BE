package com.chickenhub.shared.media;

import com.chickenhub.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Shared media upload endpoint.
 * Intentionally non-transactional so external Cloudinary I/O never holds a HikariCP DB connection.
 */
@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
@Tag(name = "Media Storage", description = "APIs for uploading product and operational images")
public class MediaController {

    private final StorageService storageService;

    @Value("${cloudinary.product-folder:chickenhub/products}")
    private String productFolder;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Tải ảnh lên Cloudinary (JPG/PNG/WebP, tối đa 5MB)")
    public ApiResponse<MediaUploadResponse> uploadImage(@RequestPart("file") MultipartFile file) {
        String imageUrl = storageService.uploadImage(file, productFolder);
        return ApiResponse.success("Tải ảnh lên thành công", new MediaUploadResponse(imageUrl));
    }
}
