package cl.jscarrera.taller.auth.dto;

import lombok.*;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private String accessToken;
    private UserDTO user;
    private Set<String> permissions;
}
