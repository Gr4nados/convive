package com.convive.app.cartera;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

import com.convive.app.comun.Formato;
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

/** Recibo de pago en PDF (RF-16). Siempre se arma con los datos guardados (regla de negocio 25). */
final class ReciboPdf {

    private static final Color PRIMARIO = new Color(0x0F, 0x76, 0x6E);
    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, PRIMARIO);
    private static final Font NEGRITA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font ENCABEZADO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

    private ReciboPdf() {
    }

    static byte[] generar(Pago pago, List<AplicacionPago> aplicaciones, BigDecimal saldoRestante, Formato formato) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(documento, salida);
            documento.open();

            documento.add(new Paragraph("Convive", TITULO));
            documento.add(new Paragraph("Recibo de pago No. " + pago.getReciboTexto(),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            documento.add(new Paragraph(" "));

            PdfPTable datos = new PdfPTable(2);
            datos.setWidthPercentage(100);
            fila(datos, "Unidad", "Torre " + pago.getUnidad().getTorre() + " · " + pago.getUnidad().getNumero());
            fila(datos, "Fecha", formato.fechaHora(pago.getFecha()));
            fila(datos, "Registrado por", pago.getRegistradoPor());
            fila(datos, "Valor pagado", formato.pesos(pago.getValor()));
            documento.add(datos);
            documento.add(new Paragraph(" "));

            documento.add(new Paragraph("Aplicación del pago", NEGRITA));
            PdfPTable detalle = new PdfPTable(new float[] {4, 2});
            detalle.setWidthPercentage(100);
            detalle.setSpacingBefore(6);
            encabezado(detalle, "Concepto");
            encabezado(detalle, "Valor");
            for (AplicacionPago aplicacion : aplicaciones) {
                String concepto = aplicacion.esInteres()
                        ? "Interés de mora · " + formato.mes(aplicacion.getInteres().getCuota().getPeriodo())
                        : "Cuota de " + formato.mes(aplicacion.getCuota().getPeriodo());
                celda(detalle, concepto, Element.ALIGN_LEFT);
                celda(detalle, formato.pesos(aplicacion.getValor()), Element.ALIGN_RIGHT);
            }
            documento.add(detalle);
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph("Saldo pendiente de la unidad después de este pago: "
                    + formato.pesos(saldoRestante), NEGRITA));
            documento.close();
            return salida.toByteArray();
        } catch (DocumentException | java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el recibo en PDF", e);
        }
    }

    private static void fila(PdfPTable tabla, String etiqueta, String valor) {
        PdfPCell a = new PdfPCell(new Phrase(etiqueta, NEGRITA));
        a.setBorder(com.lowagie.text.Rectangle.BOTTOM);
        a.setPadding(5);
        PdfPCell b = new PdfPCell(new Phrase(valor, NORMAL));
        b.setBorder(com.lowagie.text.Rectangle.BOTTOM);
        b.setPadding(5);
        tabla.addCell(a);
        tabla.addCell(b);
    }

    private static void encabezado(PdfPTable tabla, String texto) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, ENCABEZADO));
        celda.setBackgroundColor(PRIMARIO);
        celda.setPadding(5);
        tabla.addCell(celda);
    }

    private static void celda(PdfPTable tabla, String texto, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, NORMAL));
        celda.setHorizontalAlignment(alineacion);
        celda.setPadding(5);
        tabla.addCell(celda);
    }
}
