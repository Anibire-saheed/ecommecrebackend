package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

// Size limits are pinned to the actual DB column widths (addresses table,
// V1__init_schema.sql) — without them, a value could pass validation here
// and still fail at the database with a truncation error instead of a
// clean 400 response.
@Data
public class AddressRequest {

    @NotBlank(message = "Address line 1 is required")
    @Size(max = 255, message = "line1 must be at most 255 characters")
    private String line1;

    @Size(max = 255, message = "line2 must be at most 255 characters")
    private String line2;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must be at most 100 characters")
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 100, message = "State must be at most 100 characters")
    private String state;

    @Size(max = 20, message = "postalCode must be at most 20 characters")
    private String postalCode;

    @NotBlank(message = "Country is required")
    @Size(max = 100, message = "Country must be at most 100 characters")
    private String country;

    // optional — used if the frontend already has coordinates (e.g. from a map picker)
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private BigDecimal longitude;

    private boolean defaultAddress;
}
