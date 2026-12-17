package com.chickenhub.shared.media;

/**
 * Response payload returned after successfully uploading a media asset.
 */
public record MediaUploadResponse(String imageUrl) {
}
