package com.example.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Iterator;

public class QRGenerator {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Uso: java QRGenerator <enlace> <rutaSalida> [png|jpg] [dpi]");
            System.exit(1);
        }

        String text = args[0];
        String outPath = args[1];
        String format = args.length >= 3 ? args[2].toLowerCase() : "png";
        int dpi = args.length >= 4 ? Integer.parseInt(args[3]) : 300;

        double sizeCm = 5.0;
        int pixels = cmToPixels(sizeCm, dpi);

        BufferedImage qrImage = generateQrImage(text, pixels, pixels, 1);
        File outFile = new File(outPath);

        if ("png".equals(format)) {
            writePngWithDpi(qrImage, outFile, dpi);
        } else if ("jpg".equals(format) || "jpeg".equals(format)) {
            writeJpegWithDpi(qrImage, outFile, dpi);
        } else {
            throw new IllegalArgumentException("Formato no soportado: " + format);
        }

        System.out.printf("✅ Generado %s (%d×%d px, %.1f cm a %d DPI)\n",
                outFile.getAbsolutePath(), qrImage.getWidth(), qrImage.getHeight(), sizeCm, dpi);
    }

    private static int cmToPixels(double cm, int dpi) {
        double inches = cm / 2.54;
        return (int) Math.round(inches * dpi);
    }

    private static BufferedImage generateQrImage(String text, int width, int height, int quietZone) throws WriterException {
        QRCodeWriter qrWriter = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, quietZone);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

        BitMatrix bitMatrix = qrWriter.encode(text, BarcodeFormat.QR_CODE, width, height, hints);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setColor(Color.BLACK);

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (bitMatrix.get(x, y)) {
                    image.setRGB(x, y, Color.BLACK.getRGB());
                }
            }
        }

        g.dispose();
        return image;
    }

    private static void writePngWithDpi(BufferedImage image, File file, int dpi) throws IOException {
        double pixelsPerMeter = dpi / 0.0254;
        int ppm = (int) Math.round(pixelsPerMeter);

        final String formatName = "png";
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
        if (!writers.hasNext()) throw new IllegalStateException("No se encontró escritor PNG");
        ImageWriter writer = writers.next();

        ImageWriteParam writeParam = writer.getDefaultWriteParam();
        IIOMetadata metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromBufferedImageType(image.getType()), writeParam);

        if (!metadata.isReadOnly() && metadata.isStandardMetadataFormatSupported()) {
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree("javax_imageio_png_1.0");
            IIOMetadataNode pHYsNode = getChildNode(root, "pHYs");
            if (pHYsNode == null) {
                pHYsNode = new IIOMetadataNode("pHYs");
                root.appendChild(pHYsNode);
            }
            pHYsNode.setAttribute("pixelsPerUnitXAxis", Integer.toString(ppm));
            pHYsNode.setAttribute("pixelsPerUnitYAxis", Integer.toString(ppm));
            pHYsNode.setAttribute("unitSpecifier", "meter");
            metadata.setFromTree("javax_imageio_png_1.0", root);
        }

        try (var ios = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(ios);
            writer.write(metadata, new IIOImage(image, null, metadata), writeParam);
            writer.dispose();
        }
    }

    private static void writeJpegWithDpi(BufferedImage image, File file, int dpi) throws IOException {
        BufferedImage rgbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgbImage.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, rgbImage.getWidth(), rgbImage.getHeight());
        g.drawImage(image, 0, 0, null);
        g.dispose();

        final String formatName = "jpeg";
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
        if (!writers.hasNext()) throw new IllegalStateException("No se encontró escritor JPEG");
        ImageWriter writer = writers.next();

        ImageWriteParam writeParam = writer.getDefaultWriteParam();
        IIOMetadata metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromBufferedImageType(rgbImage.getType()), writeParam);

        String metaFormatName = metadata.getNativeMetadataFormatName();
        IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(metaFormatName);
        IIOMetadataNode jfifNode = getChildNode(root, "app0JFIF");
        if (jfifNode == null) {
            jfifNode = new IIOMetadataNode("app0JFIF");
            root.appendChild(jfifNode);
        }
        jfifNode.setAttribute("resUnits", "1"); // dots per inch
        jfifNode.setAttribute("Xdensity", Integer.toString(dpi));
        jfifNode.setAttribute("Ydensity", Integer.toString(dpi));
        metadata.setFromTree(metaFormatName, root);

        try (var ios = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(ios);
            writer.write(metadata, new IIOImage(rgbImage, null, metadata), writeParam);
            writer.dispose();
        }
    }

    private static IIOMetadataNode getChildNode(IIOMetadataNode rootNode, String name) {
        for (int i = 0; i < rootNode.getLength(); i++) {
            if (rootNode.item(i) instanceof IIOMetadataNode) {
                IIOMetadataNode node = (IIOMetadataNode) rootNode.item(i);
                if (name.equals(node.getNodeName())) {
                    return node;
                }
            }
        }
        return null;
    }
}
