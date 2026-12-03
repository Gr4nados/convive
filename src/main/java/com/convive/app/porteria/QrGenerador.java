package com.convive.app.porteria;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/** Genera la imagen PNG del codigo QR de un pase con ZXing (RF-31). */
final class QrGenerador {

    private QrGenerador() {
    }

    static byte[] png(String contenido, int lado) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            BitMatrix matriz = new QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, lado, lado);
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar el código QR", e);
        }
    }
}
