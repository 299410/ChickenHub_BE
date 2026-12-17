package com.chickenhub.shared.media;

import org.springframework.web.multipart.MultipartFile;

/**
 * Storage abstraction (Strategy/Adapter pattern) for uploading media assets.
 * Decouples business & web layers from specific cloud providers (Cloudinary, S3, MinIO, etc.).
 */
public interface StorageService {

    /**
     * Validates and uploads an image file to the given folder.
     *
     * @param file   uploaded multipart image file
     * @param folder logical destination folder (e.g., "chickenhub/products")
     * @return publicly accessible HTTPS URL of the uploaded image
     */
    String uploadImage(MultipartFile file, String folder);
}
