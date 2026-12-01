package cl.jscarrera.taller.attachment;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/work-orders/{orderId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {
    private static final String READ = "hasAnyAuthority('ORDER_READ_ALL','ORDER_READ_ASSIGNED')";
    private static final String WRITE = "hasAuthority('ORDER_WORK')";
    private final AttachmentService service;

    @GetMapping
    @PreAuthorize(READ)
    public List<AttachmentService.Response> list(@PathVariable Long orderId) {
        return service.list(orderId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(WRITE)
    public AttachmentService.Response upload(@PathVariable Long orderId, @RequestParam("file") MultipartFile file,
                                             @RequestParam(required = false) String stage,
                                             @RequestParam(defaultValue = "false") boolean publicVisible) {
        return service.upload(orderId, file, stage, publicVisible);
    }

    @GetMapping("/{id}/content")
    @PreAuthorize(READ)
    public ResponseEntity<Resource> content(@PathVariable Long orderId, @PathVariable Long id) {
        AttachmentService.Download d = service.download(orderId, id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(d.attachment().getMimeType()))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(d.attachment().getFileName()).build().toString())
            .body(d.resource());
    }

    @PatchMapping("/{id}/public")
    @PreAuthorize(WRITE)
    public AttachmentService.Response setPublic(@PathVariable Long orderId, @PathVariable Long id,
                                                @RequestParam boolean value) {
        return service.setPublic(orderId, id, value);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(WRITE)
    public void delete(@PathVariable Long orderId, @PathVariable Long id) {
        service.delete(orderId, id);
    }
}
