package com.convive.app.convivencia;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.convive.app.comun.Formato;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/** Comprobante de reserva o de cancelacion en PDF (RF-23, RF-24). Se arma con los datos guardados. */
final class ComprobantePdf {

    private static final Color PRIMARIO = new Color(0x0F, 0x76, 0x6E);
    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, PRIMARIO);
    private static final Font NEGRITA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);

    private ComprobantePdf() {
    }

    static byte[] generar(Reserva reserva, boolean cancelacion, Formato formato) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.add(new Paragraph("Convive", TITULO));
            documento.add(new Paragraph(cancelacion ? "Comprobante de cancelación de reserva" : "Comprobante de reserva",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            documento.add(new Paragraph(" "));

            PdfPTable datos = new PdfPTable(2);
            datos.setWidthPercentage(100);
            fila(datos, "Código", reserva.getCodigo());
            fila(datos, "Zona común", reserva.getZona().getNombre());
            fila(datos, "Unidad", "Torre " + reserva.getUnidad().getTorre() + " · " + reserva.getUnidad().getNumero());
            fila(datos, "Fecha", formato.fecha(reserva.getFecha()));
            fila(datos, "Horario", formato.hora(reserva.getHoraInicio()) + " a " + formato.hora(reserva.getHoraFin()));
            fila(datos, "Reservada por", reserva.getReservadaPor());
            fila(datos, "Tarifa", reserva.getTarifa() == null ? "Sin costo" : formato.pesos(reserva.getTarifa()));
            if (cancelacion) {
                fila(datos, "Cancelada el", formato.fechaHora(reserva.getCanceladaEn()));
            }
            documento.add(datos);
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph(cancelacion
                    ? "El horario quedó libre para otros residentes."
                    : "Presenta este código si te lo piden en la zona común.", NORMAL));
            documento.close();
            return salida.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("No se pudo generar el comprobante en PDF", e);
        }
    }

    private static void fila(PdfPTable tabla, String etiqueta, String valor) {
        PdfPCell a = new PdfPCell(new Phrase(etiqueta, NEGRITA));
        a.setBorder(Rectangle.BOTTOM);
        a.setPadding(5);
        PdfPCell b = new PdfPCell(new Phrase(valor, NORMAL));
        b.setBorder(Rectangle.BOTTOM);
        b.setPadding(5);
        tabla.addCell(a);
        tabla.addCell(b);
    }
}
