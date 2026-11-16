package cl.jscarrera.taller.user.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateUserRequest {
    private String email;
    private Long roleId;
    private Boolean active;
}
