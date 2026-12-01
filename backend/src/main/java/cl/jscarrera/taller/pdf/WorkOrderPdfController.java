package cl.jscarrera.taller.pdf;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/work-orders")
@RequiredArgsConstructor
public class WorkOrderPdfController {
    private final WorkOrderPdfService service;

    @GetMapping("/{id}/pdf")
    @PreAuthorize("hasAuthority('ORDER_READ_ALL')")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        byte[] body = service.render(id);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename("orden-" + id + ".pdf").build().toString())
            .body(body);
    }
}
