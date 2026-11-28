package com.ethica.marketplace.entity;

import com.ethica.marketplace.entity.enums.VerifyMethod;
import com.ethica.marketplace.entity.enums.VerifyStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "addresses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String line1;

    private String line2;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(nullable = false)
    private String country;

    private BigDecimal latitude;

    private BigDecimal longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerifyStatus verifyStatus;

    @Enumerated(EnumType.STRING)
    private VerifyMethod verifyMethod;

    private LocalDateTime verifiedAt;

    // Java/JSON field is "defaultAddress" (renamed from "isDefault" to avoid
    // a Lombok/Jackson gotcha — see git history / prior conversation), but
    // the DB column is still "is_default" from the original migration —
    // pinned explicitly so ddl-auto=validate doesn't fail looking for a
    // column named "default_address" that was never created.
    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.verifyStatus == null) {
            this.verifyStatus = VerifyStatus.PENDING;
        }
    }
}
