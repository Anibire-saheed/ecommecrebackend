package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.ethica.marketplace.entity.enums.StoreType;
import lombok.Data;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;

@Data
public class SellerApplicationRequest {
    @NotBlank(message = "Business name is required")
    @Size(max = 255, message = "Business name must be at most 255 characters")
    private String businessName;

    private StoreType storeType = StoreType.OTHER;

    @Size(max = 255, message = "Location address must be at most 255 characters")
    private String locationAddress;

    @Size(max = 100, message = "City must be at most 100 characters")
    private String city;

    @Size(max = 100, message = "State must be at most 100 characters")
    private String state;

    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private BigDecimal longitude;

    @Size(max = 100, message = "Business registration number must be at most 100 characters")
    private String businessRegNumber;

    @NotBlank(message = "A document URL (proof of business) is required")
    @URL(message = "docUrl must be a valid URL")
    @Size(max = 500, message = "docUrl must be at most 500 characters")
    private String docUrl;
}
