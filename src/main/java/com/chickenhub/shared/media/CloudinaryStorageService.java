package com.chickenhub.shared.media;

import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import com.cloudinary.Cloudinary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Cloudinary adapter implementing {@link StorageService}.
 * Enforces file size/type guardrails and lazily checks credentials so app startup never breaks in dev.
 */
@Slf4j
@Service
public class CloudinaryStorageService implements StorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5MB
    public static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private volatile Cloudinary cloudinaryClient;

    public CloudinaryStorageService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {
        this.cloudName = cloudName != null ? cloudName.trim() : "";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.apiSecret = apiSecret != null ? apiSecret.trim() : "";
    }

    @Override
    public String uploadImage(MultipartFile file, String folder) {
        validateFile(file);
        Cloudinary client = getOrCreateClient();

        try {
            Map<String, Object> options = Map.of(
                    "folder", folder != null && !folder.isBlank() ? folder.trim() : "chickenhub/products",
                    "resource_type", "image"
            );
            Map<?, ?> uploadResult = client.uploader().upload(file.getBytes(), options);
            Object secureUrl = uploadResult.get("secure_url");
            if (secureUrl == null || secureUrl.toString().isBlank()) {
                throw new BaseException(ErrorCode.INTERNAL_SERVER_ERROR, "Cloudinary không trả về đường dẫn ảnh hợp lệ");
            }
            String url = secureUrl.toString();
            log.info("Uploaded image to Cloudinary folder '{}' ({} bytes)", options.get("folder"), file.getSize());
            return url;
        } catch (BaseException ex) {
            throw ex;
        } catch (IOException ex) {
            log.error("Failed to upload image to Cloudinary", ex);
            throw new BaseException(ErrorCode.INTERNAL_SERVER_ERROR, "Tải ảnh lên Cloudinary thất bại, vui lòng thử lại");
        } catch (RuntimeException ex) {
            log.error("Unexpected Cloudinary upload error", ex);
            throw new BaseException(ErrorCode.INTERNAL_SERVER_ERROR, "Lỗi kết nối dịch vụ lưu trữ ảnh: " + ex.getMessage());
        }
    }

    void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Vui lòng chọn file ảnh để tải lên");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Kích thước ảnh vượt quá giới hạn cho phép (tối đa 5MB)");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.trim().toLowerCase(Locale.ROOT))) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Chỉ hỗ trợ định dạng ảnh JPG, PNG hoặc WebP");
        }
    }

    private Cloudinary getOrCreateClient() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new BaseException(
                    ErrorCode.INTERNAL_SERVER_ERROR,
                    "Chưa cấu hình Cloudinary (CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET) trong file .env"
            );
        }
        if (cloudinaryClient == null) {
            synchronized (this) {
                if (cloudinaryClient == null) {
                    cloudinaryClient = new Cloudinary(Map.of(
                            "cloud_name", cloudName,
                            "api_key", apiKey,
                            "api_secret", apiSecret,
                            "secure", true
                    ));
                }
            }
        }
        return cloudinaryClient;
    }
}
