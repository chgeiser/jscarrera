package cl.jscarrera.taller.permission.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionDTO {
    private Long id;
    private String code;
    private String name;
    private String description;
}
