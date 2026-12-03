package com.convive.app.comun;

import java.io.IOException;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

/** Apoyo de pruebas: extrae el texto de un PDF generado con OpenPDF para comprobar su contenido. */
public final class PdfTexto {

    private PdfTexto() {
    }

    /** Texto de todas las paginas, sin espacios (los separadores de miles y de hora varian al extraer). */
    public static String compacto(byte[] pdf) throws IOException {
        StringBuilder texto = new StringBuilder();
        PdfReader lector = new PdfReader(pdf);
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(lector);
            for (int pagina = 1; pagina <= lector.getNumberOfPages(); pagina++) {
                texto.append(extractor.getTextFromPage(pagina));
            }
        } finally {
            lector.close();
        }
        return sinEspacios(texto.toString());
    }

    public static String sinEspacios(String texto) {
        return texto.replaceAll("[\\s\\u00a0\\u202f]", "");
    }
}
