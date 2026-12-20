package com.dess.platform.web;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.Map;

/**
 * Server side QR rendering as inline SVG, ZXing core, Apache
 * License 2.0. No image file, no external service, no cost.
 */
final class QrSvg
{
    private QrSvg()
    {
    }

    static String render(String content)
    {
        try
        {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE,
                    0, 0, Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                            EncodeHintType.MARGIN, 2,
                            EncodeHintType.CHARACTER_SET, "UTF-8"));
            StringBuilder svg = new StringBuilder();
            svg.append("<svg class=\"attendance-qr\" viewBox=\"0 0 ")
                    .append(matrix.getWidth()).append(' ').append(matrix.getHeight())
                    .append("\" role=\"img\" aria-label=\"QR\">")
                    .append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
                    .append("<path fill=\"#111111\" d=\"");
            for (int y = 0; y < matrix.getHeight(); y++)
            {
                for (int x = 0; x < matrix.getWidth(); x++)
                {
                    if (matrix.get(x, y))
                    {
                        svg.append('M').append(x).append(' ').append(y)
                                .append("h1v1h-1z");
                    }
                }
            }
            svg.append("\"/></svg>");
            return svg.toString();
        }
        catch (WriterException exception)
        {
            throw new IllegalStateException("QR generation failed", exception);
        }
    }
}
