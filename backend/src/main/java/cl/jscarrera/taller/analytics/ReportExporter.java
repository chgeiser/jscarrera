package cl.jscarrera.taller.analytics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import cl.jscarrera.taller.common.BusinessException;

@Component
public class ReportExporter {
    private static final DateTimeFormatter DATE_TIME =
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.of("America/Santiago"));

    public byte[] toXlsx(ReportTable table) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Reporte");
            Font bold = wb.createFont();
            bold.setBold(true);
            CellStyle head = wb.createCellStyle();
            head.setFont(bold);

            sheet.createRow(0).createCell(0).setCellValue(table.title() + " - " + table.subtitle());
            Row header = sheet.createRow(2);
            for (int c = 0; c < table.headers().size(); c++) {
                header.createCell(c).setCellValue(table.headers().get(c));
                header.getCell(c).setCellStyle(head);
            }
            int r = 3;
            for (List<Object> row : table.rows()) {
                fill(sheet.createRow(r++), row, null);
            }
            if (table.totals() != null) {
                fill(sheet.createRow(r), table.totals(), head);
            }
            for (int c = 0; c < table.headers().size(); c++) {
                sheet.autoSizeColumn(c);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("No se pudo generar el Excel");
        }
    }

    private void fill(Row row, List<Object> values, CellStyle style) {
        for (int c = 0; c < values.size(); c++) {
            Object v = values.get(c);
            if (v == null) {
                continue;
            }
            var cell = row.createCell(c);
            if (v instanceof Number n) {
                cell.setCellValue(n.doubleValue());
            } else {
                cell.setCellValue(text(v));
            }
            if (style != null) {
                cell.setCellStyle(style);
            }
        }
    }

    public byte[] toPdf(ReportTable table) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph(table.title(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
            doc.add(new Paragraph(table.subtitle(), FontFactory.getFont(FontFactory.HELVETICA, 9)));
            doc.add(new Paragraph(" "));
            PdfPTable pdf = new PdfPTable(table.headers().size());
            pdf.setWidthPercentage(100);
            for (String h : table.headers()) {
                pdf.addCell(cell(h, true, false));
            }
            for (List<Object> row : table.rows()) {
                addRow(pdf, row, false);
            }
            if (table.totals() != null) {
                addRow(pdf, table.totals(), true);
            }
            doc.add(pdf);
        } catch (DocumentException e) {
            throw new BusinessException("No se pudo generar el PDF");
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return out.toByteArray();
    }

    private void addRow(PdfPTable pdf, List<Object> row, boolean bold) {
        for (Object v : row) {
            pdf.addCell(cell(text(v), bold, v instanceof Number));
        }
    }

    private PdfPCell cell(String value, boolean bold, boolean right) {
        PdfPCell c = new PdfPCell(new Phrase(value, FontFactory.getFont(
            bold ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA, 8)));
        if (right) {
            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        }
        return c;
    }

    private static String text(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof java.sql.Timestamp t) {
            return DATE_TIME.format(t.toInstant());
        }
        if (v instanceof BigDecimal b) {
            return b.stripTrailingZeros().scale() < 0 ? b.setScale(0).toPlainString() : b.toPlainString();
        }
        return v.toString();
    }
}
