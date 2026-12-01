package cl.jscarrera.taller.attachment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.common.CurrentUser;
import cl.jscarrera.taller.common.NotFoundException;
import cl.jscarrera.taller.workorder.WorkOrderService;
import lombok.RequiredArgsConstructor;

/** Adjuntos de órdenes de trabajo (fotos antes/durante/después, PDF) guardados en disco. */
@Service
@RequiredArgsConstructor
public class AttachmentService {
    public static final String OWNER_ORDER = "WORK_ORDER";
    private static final Set<String> STAGES = Set.of("BEFORE", "DURING", "AFTER");
    private static final Map<String, String> EXTENSIONS = Map.of(
        "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp", "application/pdf", ".pdf");

    private final AttachmentRepository repository;
    private final WorkOrderService orders;
    private final CurrentUser currentUser;

    @Value("${app.storage.path:./uploads}")
    private String storagePath;

    public record Download(Attachment attachment, Resource resource) {}

    public record Response(Long id, String stage, String fileName, String mimeType, long sizeBytes,
                           boolean publicVisible, Instant createdAt) {
        static Response from(Attachment a) {
            return new Response(a.getId(), a.getStage(), a.getFileName(), a.getMimeType(), a.getSizeBytes(),
                a.isPublicVisible(), a.getCreatedAt());
        }
    }

    @Transactional(readOnly = true)
    public List<Response> list(Long orderId) {
        orders.find(orderId);
        return repository.findByOwnerTypeAndOwnerIdOrderByIdAsc(OWNER_ORDER, orderId).stream().map(Response::from).toList();
    }

    @Transactional
    public Response upload(Long orderId, MultipartFile file, String stage, boolean publicVisible) {
        orders.find(orderId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Archivo vacío");
        }
        if (stage != null && !STAGES.contains(stage)) {
            throw new BusinessException("Etapa inválida");
        }
        String ext = EXTENSIONS.get(file.getContentType());
        if (ext == null) {
            throw new BusinessException("Tipo de archivo no permitido (solo JPG, PNG, WEBP o PDF)");
        }

        String relative = OWNER_ORDER.toLowerCase() + "/" + orderId + "/" + UUID.randomUUID() + ext;
        Path root = Path.of(storagePath).toAbsolutePath().normalize();
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("Ruta inválida");
        }
        try {
            Files.createDirectories(target.getParent());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(file.getInputStream(), digest)) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            if (!matchesSignature(target, file.getContentType())) {
                Files.deleteIfExists(target);
                throw new BusinessException("El contenido no coincide con el tipo de archivo");
            }
            Attachment saved = repository.save(Attachment.builder()
                .ownerType(OWNER_ORDER).ownerId(orderId).stage(stage).fileName(safeName(file.getOriginalFilename()))
                .storagePath(relative).mimeType(file.getContentType()).sizeBytes(Files.size(target))
                .sha256(HexFormat.of().formatHex(digest.digest())).publicVisible(publicVisible)
                .uploadedBy(currentUser.id()).build());
            return Response.from(saved);
        } catch (IOException | java.security.NoSuchAlgorithmException e) {
            throw new BusinessException("No se pudo guardar el archivo");
        }
    }

    @Transactional(readOnly = true)
    public Download download(Long orderId, Long id) {
        Attachment a = find(orderId, id);
        Path path = Path.of(storagePath).toAbsolutePath().normalize().resolve(a.getStoragePath()).normalize();
        if (!Files.isReadable(path)) {
            throw new NotFoundException("Archivo no disponible");
        }
        return new Download(a, new FileSystemResource(path));
    }

    @Transactional
    public Response setPublic(Long orderId, Long id, boolean value) {
        Attachment a = find(orderId, id);
        a.setPublicVisible(value);
        return Response.from(a);
    }

    @Transactional
    public void delete(Long orderId, Long id) {
        Attachment a = find(orderId, id);
        repository.delete(a);
        try {
            Files.deleteIfExists(Path.of(storagePath).toAbsolutePath().normalize().resolve(a.getStoragePath()));
        } catch (IOException ignored) {
            // el registro ya fue eliminado; el archivo huérfano no afecta al sistema
        }
    }

    private Attachment find(Long orderId, Long id) {
        return repository.findById(id)
            .filter(a -> OWNER_ORDER.equals(a.getOwnerType()) && a.getOwnerId().equals(orderId))
            .orElseThrow(() -> new NotFoundException("Adjunto no encontrado"));
    }

    private static String safeName(String name) {
        String base = name == null ? "archivo" : Path.of(name.replace('\\', '/')).getFileName().toString();
        base = base.replaceAll("[^A-Za-z0-9._ -]", "_");
        return base.length() > 200 ? base.substring(base.length() - 200) : base;
    }

    private static boolean matchesSignature(Path file, String mime) throws IOException {
        byte[] h = new byte[12];
        try (InputStream in = Files.newInputStream(file)) {
            if (in.read(h) < 12) {
                return false;
            }
        }
        return switch (mime) {
            case "image/jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8;
            case "image/png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "image/webp" -> h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F' && h[8] == 'W';
            case "application/pdf" -> h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            default -> false;
        };
    }
}
