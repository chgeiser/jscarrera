package cl.jscarrera.taller.auth.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleDTO {
    private Long id;
    private String code;
    private String name;
    private String description;
}
