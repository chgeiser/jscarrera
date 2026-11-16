package cl.jscarrera.taller.common.dto;

/**
 * Adjuntos públicos (fotos de diagnóstico, reportes).
 * Solo incluye los marcados como públicos (public_visible = true).
 */
public record PublicAttachmentDto(
    String filename,
    String mimeType,
    String url,
    String stage  // ANTES, DURANTE, DESPUES
) {}
