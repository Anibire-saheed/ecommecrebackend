package com.ethica.marketplace.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SellerDocumentService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final String FOLDER = "markethub/seller-documents";
    private static final java.util.Set<String> ALLOWED_TYPES = java.util.Set.of(
            "application/pdf", "image/jpeg", "image/png");

    private final Cloudinary cloudinary;

    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CAC document is required and cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("CAC document must not exceed 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Upload a PDF, JPG, or PNG document");
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", FOLDER,
                    "resource_type", "raw"));
            Object secureUrl = result.get("secure_url");
            if (!(secureUrl instanceof String url) || url.isBlank()) {
                throw new IllegalStateException("Cloudinary did not return a secure document URL");
            }
            return url;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("CAC document upload failed", e);
        }
    }
}
