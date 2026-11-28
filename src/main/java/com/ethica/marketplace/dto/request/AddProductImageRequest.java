package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.URL;

@Data
public class AddProductImageRequest {
    @NotBlank(message = "imageUrl is required")
    @URL(message = "imageUrl must be a valid URL")
    @Size(max = 1000, message = "imageUrl must be at most 1000 characters")
    private String imageUrl;

    private int sortOrder;
}
