package cl.jscarrera.taller.user.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserRequest {
    private String username;
    private String fullName;
    private String email;
    private String password;
    private Long roleId;
}
