/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import org.springframework.stereotype.Service;

@Service
public class BarcodeService {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 100;

    public String generateBarcodeBase64(String code) {
        try {
            Code128Writer writer = new Code128Writer();
            BitMatrix matrix = writer.encode(code, BarcodeFormat.CODE_128, 300, 100);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
            byte[] imageBytes = baos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
        }
        catch (Exception e) {
            throw new RuntimeException("Gagal generate barcode: " + e.getMessage(), e);
        }
    }

    public String generateUniqueBarcode(String prefix) {
        long timestamp = System.currentTimeMillis();
        int random = (int)(Math.random() * 9000.0) + 1000;
        return prefix + "-" + timestamp + "-" + random;
    }

    public String generateItemCode(String categoryPrefix, int sequenceNumber) {
        return String.format("%s-%06d", categoryPrefix.toUpperCase(), sequenceNumber);
    }
}

