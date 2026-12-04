package com.ethica.marketplace.entity;

import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.RegistrationType;
import com.ethica.marketplace.entity.enums.StoreType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "seller_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private String businessName;

    @Column(name = "business_email")
    private String businessEmail;

    @Column(name = "business_phone", length = 32)
    private String businessPhone;

    @Column(name = "nin", length = 11)
    private String nin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private StoreType storeType;

    @Column(name = "location_address", length = 255)
    private String locationAddress;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "registration_type", nullable = false, length = 20)
    private RegistrationType registrationType;

    private String businessRegNumber;

    private String docUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus approvalStatus;

    private LocalDateTime approvedAt;

    private String rejectionReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.approvalStatus == null) {
            this.approvalStatus = ApprovalStatus.PENDING;
        }
        if (this.storeType == null) {
            this.storeType = StoreType.OTHER;
        }
        if (this.registrationType == null) {
            this.registrationType = RegistrationType.UNREGISTERED;
        }
    }
}
