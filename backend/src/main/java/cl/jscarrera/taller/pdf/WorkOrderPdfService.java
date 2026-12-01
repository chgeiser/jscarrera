package cl.jscarrera.taller.pdf;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import cl.jscarrera.taller.common.BusinessException;
import cl.jscarrera.taller.customer.Customer;
import cl.jscarrera.taller.customer.CustomerService;
import cl.jscarrera.taller.vehicle.Vehicle;
import cl.jscarrera.taller.vehicle.VehicleService;
import cl.jscarrera.taller.workorder.WorkOrderDtos;
import cl.jscarrera.taller.workorder.WorkOrderService;
import lombok.RequiredArgsConstructor;

/** Genera el PDF de una orden de trabajo para el cliente (sin costos internos). */
@Service
@RequiredArgsConstructor
public class WorkOrderPdfService {
    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final DateTimeFormatter DATE =
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.of("America/Santiago"));

    private final WorkOrderService orders;
    private final CustomerService customers;
    private final VehicleService vehicles;

    @Transactional(readOnly = true)
    public byte[] render(Long orderId) {
        WorkOrderDtos.Detail d = orders.get(orderId);
        Customer c = customers.find(d.order().customerId());
        Vehicle v = vehicles.find(d.order().vehicleId());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("Orden de trabajo N° " + d.order().number(), TITLE));
            doc.add(new Paragraph("Estado: " + d.order().statusLabel() + "   Ingreso: " + DATE.format(d.order().entryAt()),
                NORMAL));
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Cliente", BOLD));
            doc.add(new Paragraph(c.getFirstName() + " " + nullToEmpty(c.getLastName()) + "  -  RUT " + c.getRut()
                + (c.getPhone() == null ? "" : "  -  " + c.getPhone()), NORMAL));
            doc.add(new Paragraph("Vehículo", BOLD));
            doc.add(new Paragraph(v.getPlate() + "  -  " + v.getBrand() + " " + v.getModel()
                + (v.getYear() == null ? "" : " " + v.getYear()) + "  -  " + d.entryMileage() + " km", NORMAL));
            if (d.customerComplaint() != null && !d.customerComplaint().isBlank()) {
                doc.add(new Paragraph("Motivo de ingreso", BOLD));
                doc.add(new Paragraph(d.customerComplaint(), NORMAL));
            }
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(new float[] {5, 1.2f, 2, 2});
            table.setWidthPercentage(100);
            for (String h : new String[] {"Detalle", "Cant.", "Precio", "Subtotal"}) {
                PdfPCell cell = new PdfPCell(new Phrase(h, BOLD));
                cell.setBackgroundColor(java.awt.Color.LIGHT_GRAY);
                table.addCell(cell);
            }
            for (WorkOrderDtos.ItemResponse i : d.items()) {
                row(table, "Mano de obra: " + i.description(), "1", i.laborPrice(), i.laborPrice());
                for (WorkOrderDtos.PartResponse p : i.parts()) {
                    row(table, "  Repuesto: " + p.description(), p.quantity().stripTrailingZeros().toPlainString(),
                        p.salePrice(), p.quantity().multiply(p.salePrice()).setScale(2, RoundingMode.HALF_UP));
                }
            }
            doc.add(table);
            doc.add(new Paragraph(" "));

            BigDecimal net = d.laborTotal().add(d.partsTotal()).subtract(d.discount()).max(BigDecimal.ZERO);
            totals(doc, "Mano de obra", d.laborTotal());
            totals(doc, "Repuestos", d.partsTotal());
            totals(doc, "Descuento", d.discount().negate());
            totals(doc, "Neto", net);
            totals(doc, "IVA (" + d.taxRate().stripTrailingZeros().toPlainString() + "%)",
                d.order().totalBilled().subtract(net));
            Paragraph total = new Paragraph("TOTAL: " + money(d.order().totalBilled()), TITLE);
            total.setAlignment(Element.ALIGN_RIGHT);
            doc.add(total);
        } catch (DocumentException e) {
            throw new BusinessException("No se pudo generar el PDF");
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return out.toByteArray();
    }

    private static void row(PdfPTable t, String text, String qty, BigDecimal price, BigDecimal sub) {
        t.addCell(new Phrase(text, NORMAL));
        t.addCell(new Phrase(qty, NORMAL));
        t.addCell(new Phrase(money(price), NORMAL));
        t.addCell(new Phrase(money(sub), NORMAL));
    }

    private static void totals(Document doc, String label, BigDecimal value) throws DocumentException {
        Paragraph p = new Paragraph(label + ": " + money(value), NORMAL);
        p.setAlignment(Element.ALIGN_RIGHT);
        doc.add(p);
    }

    private static String money(BigDecimal v) {
        return "$" + NumberFormat.getIntegerInstance(new Locale("es", "CL")).format(v.setScale(0, RoundingMode.HALF_UP));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
