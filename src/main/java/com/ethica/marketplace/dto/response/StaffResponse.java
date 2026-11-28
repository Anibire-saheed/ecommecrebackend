package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.PermissionScope;
import com.ethica.marketplace.entity.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffResponse {
    private Long id;
    private String email;
    private String firstName;
    private String lastName;
    private UserStatus status;
    private List<PermissionScope> permissions;

    public static StaffResponse fromEntity(User user, List<PermissionScope> permissions) {
        return StaffResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .status(user.getStatus())
                .permissions(permissions)
                .build();
    }
}
