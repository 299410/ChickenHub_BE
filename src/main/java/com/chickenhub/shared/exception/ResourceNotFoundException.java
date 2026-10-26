package com.chickenhub.shared.exception;

public class ResourceNotFoundException extends BaseException {

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(ErrorCode.RESOURCE_NOT_FOUND, String.format("Không tìm thấy %s với mã: %s", resourceName, identifier));
    }

    public ResourceNotFoundException(ErrorCode specificErrorCode, String message) {
        super(specificErrorCode, message);
    }
}
