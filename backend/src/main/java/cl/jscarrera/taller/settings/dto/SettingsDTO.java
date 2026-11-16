package cl.jscarrera.taller.settings.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettingsDTO {
    private String key;
    private String value;
    private String description;
}
