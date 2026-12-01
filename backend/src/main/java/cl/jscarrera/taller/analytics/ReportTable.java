package cl.jscarrera.taller.analytics;

import java.util.List;

/** Tabla genérica de un reporte; se renderiza como JSON, Excel o PDF. */
public record ReportTable(String title, String subtitle, List<String> headers, List<List<Object>> rows,
                          List<Object> totals) {}
