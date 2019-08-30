package org.nrg.dicom.blankPixelData;

//import ij.ImagePlus;
import org.dcm4che3.data.*;
import org.dcm4che3.imageio.codec.Decompressor;
import org.dcm4che3.imageio.codec.ImageWriterFactory;
import org.dcm4che3.imageio.plugins.dcm.DicomImageReadParam;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.weasis.opencv.op.ImageProcessor;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class BlankPixelData {
    private static final ElementDictionary dict = ElementDictionary.getStandardElementDictionary();
    private final ImageReader imageReader = ImageIO.getImageReadersByFormatName("DICOM").next();
//    private final ImageWriter imageWriter = ImageIO.getImageWritersByFormatName("DICOM").next();
    private ImageWriter imageWriter;

    public static void main(String[] args) {
        try {
            BlankPixelData bpd = new BlankPixelData();
            System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
//            System.load("/Users/drm/Library/Java/Extensions/libopencv_java.jnilib");
//            ClassLoader.getSystemClassLoader().getParent()
//            System.loadLibrary( "opencv_java");
            bpd.processImage_CTract_US_Weasis();
        }
        catch( IOException e) {
            e.printStackTrace();
        }
    }

    public void processImage_CTract_US_Weasis() throws IOException {

//        File srcImageFile = new File("/Users/drm/Box/MR18840/IM-0001-0000.dcm");
        File srcImageFile = new File("/Users/drm/Box/CTRACT_BURNED_IN_PHI/Northwestern_TestCase1_US1/SCANS/1-Venous/DICOM/Northwestern_TestCase1.US.CTRACT.1.1.20180515.093201.11a5qkb.dcm");
        File dstImageFile = new File("/Users/drm/Box/CTRACT_BURNED_IN_PHI/Northwestern_TestCase1_US1/SCANS/1-Venous/DICOM/Northwestern_TestCase1.US.CTRACT.1.1.20180515.093201.11a5qkb-mod.dcm");
        ImageInputStream iis = ImageIO.createImageInputStream( srcImageFile);
        DicomInputStream dis = new DicomInputStream( srcImageFile);
        imageReader.setInput(dis);
        int frame = 1;
        DicomImageReadParam param = (DicomImageReadParam) imageReader.getDefaultReadParam();
        BufferedImage bi =  imageReader.read(frame-1, param);

        Attributes attributes = read( srcImageFile.toPath());
        System.out.println( "rows: " + attributes.getString( Tag.Rows) + " cols: " + attributes.getString( Tag.Columns));
        System.out.println("samples per pixel: " + attributes.getString( Tag.SamplesPerPixel));
        System.out.println("bits allocated: " + attributes.getString( Tag.BitsAllocated));
        System.out.println("bits stored: " + attributes.getString( Tag.BitsStored));
        System.out.println("high bit: " + attributes.getString( Tag.HighBit));

        Shape shape = new Rectangle2D.Float(0, 0, 200, 100);
        Color color = Color.RED;

        BufferedImage dst_bi = ImageProcessor.drawShape( bi, shape, color);

        DicomOutputStream ios = new DicomOutputStream( dstImageFile);
        imageWriter = ImageWriterFactory.getImageWriter( ImageWriterFactory.getImageWriterParam( UID.ExplicitVRLittleEndian));
        imageWriter.setOutput(ios);
        imageWriter.write( dst_bi);
    }

    public void processImage_CTract_US() throws IOException {

//        File srcImageFile = new File("/Users/drm/Box/MR18840/IM-0001-0000.dcm");
        File srcImageFile = new File("/Users/drm/Box/CTRACT_BURNED_IN_PHI/Northwestern_TestCase1_US1/SCANS/1-Venous/DICOM/Northwestern_TestCase1.US.CTRACT.1.1.20180515.093201.11a5qkb.dcm");
        File dstImageFile = new File("/Users/drm/Box/CTRACT_BURNED_IN_PHI/Northwestern_TestCase1_US1/SCANS/1-Venous/DICOM/Northwestern_TestCase1.US.CTRACT.1.1.20180515.093201.11a5qkb-mod.dcm");
        ImageInputStream iis = ImageIO.createImageInputStream( srcImageFile);

        Attributes attributes = read( srcImageFile.toPath());
        System.out.println( "rows: " + attributes.getString( Tag.Rows) + " cols: " + attributes.getString( Tag.Columns));
        System.out.println("samples per pixel: " + attributes.getString( Tag.SamplesPerPixel));
        System.out.println("bits allocated: " + attributes.getString( Tag.BitsAllocated));
        System.out.println("bits stored: " + attributes.getString( Tag.BitsStored));
        System.out.println("high bit: " + attributes.getString( Tag.HighBit));

        BufferedImage image = readImage( iis, 1);

//        byte[] bytes = attributes.getSafeBytes(Tag.PixelData);
//        System.out.println( bytes.length);

        addRectangle( image, 0, 750, 67, 1174, 34);
//        addRectangle( attributes, 0, 750, 67, 1174, 34);

        DicomOutputStream ios = new DicomOutputStream( dstImageFile);
        imageWriter = ImageWriterFactory.getImageWriter( ImageWriterFactory.getImageWriterParam( UID.JPEGBaseline1));
        imageWriter.setOutput(ios);
        imageWriter.write( image);
    }

    public BufferedImage addRectangle( BufferedImage bi, int t, int l, int b, int r, int value) throws IOException {
        int rows = bi.getHeight();
        int cols = bi.getWidth();
        Graphics2D g = bi.createGraphics();
        g.setColor(Color.red);
        g.fill(new Rectangle2D.Float(0, 0, 200, 100));
        g.dispose();

        return bi;
    }

    public void processImage() throws IOException {

//        File srcImageFile = new File("/Users/drm/projects/data/transfersyntax/0020.dcm");
        File srcImageFile = new File("/Users/drm/projects/data/transfersyntax/0003.dcm");
//        File srcImageFile = new File("src/main/resources/img2.dcm");
//        File srcImageFile = new File("/Users/drm/projects/data/transfersyntax/US-PAL-8-10x-echo.dcm"));
        ImageInputStream iis = ImageIO.createImageInputStream( srcImageFile);
        try {
            int frame = 1;
            BufferedImage bi = readImage(iis, frame);
//            bi.getData()
            System.out.println( "bi: " + bi);
            int[] iarray = new int[100*100];
            bi.getData().getPixels( 200, 200, 100, 100, iarray);

//            drawRectangle( bi);

            imageWriter = ImageWriterFactory.getImageWriter( ImageWriterFactory.getImageWriterParam( UID.ExplicitVRLittleEndian));
            ImageOutputStream ios = ImageIO.createImageOutputStream( new File("src/main/resources/bi-out.dcm"));
            writeImage(ios, bi);
        }
        finally {
            try { iis.close(); } catch (IOException ignore) {}
        }
    }

    public void process() throws IOException {
        Attributes attributes = read( Paths.get("src/main/resources/img2-evr-be.dcm"));
        System.out.println( "rows: " + attributes.getString( Tag.Rows) + " cols: " + attributes.getString( Tag.Columns));
        System.out.println("samples per pixel: " + attributes.getString( Tag.SamplesPerPixel));
        System.out.println("bits allocated: " + attributes.getString( Tag.BitsAllocated));
        System.out.println("bits stored: " + attributes.getString( Tag.BitsStored));
        System.out.println("high bit: " + attributes.getString( Tag.HighBit));
        System.out.println(" " + attributes.getString( "CAP WR", 0x00771001));
        byte[] bytes = attributes.getSafeBytes(Tag.PixelData);
        System.out.println( bytes.length);

        addRectangle( attributes, 100, 100, 200, 200, 66);
        addRectangle( attributes, 1689, 1183, 1987, 1231, 66);
        addRectangle( attributes, 1183, 1689, 1231, 1987, 66);

        write( attributes, Paths.get("src/main/resources/img2_mod.dcm"));
    }

    public Attributes read(Path path) throws IOException {
        try (DicomInputStream din = new DicomInputStream(path.toFile())) {
            String ts = din.getTransferSyntax();
            Attributes attributes = din.readDataset(-1,-1);
            attributes.setString( Tag.TransferSyntaxUID, dict.vrOf(Tag.TransferSyntaxUID), ts);
            return attributes;
        }
    }

    public void write( Attributes dobj, Path path) throws IOException {
        Path parent = path.getParent();
        if( parent != null) {
            Files.createDirectories(path.getParent());
        }
        try (DicomOutputStream dos = new DicomOutputStream( path.toFile())) {
            Attributes fmi = Attributes.createFileMetaInformation( dobj.getString(Tag.SOPInstanceUID),
                    dobj.getString(Tag.SOPClassUID),
                    dobj.getString(Tag.TransferSyntaxUID, UID.ExplicitVRLittleEndian));
            dos.writeDataset(fmi, dobj);
        }
    }

    private void drawRectangle(BufferedImage bi) {
        // Create a graphics context on the buffered image
        Graphics2D g2d = bi.createGraphics();

        // Draw on the buffered image
        g2d.setColor(Color.red);
        g2d.fill(new Rectangle2D.Float(0, 0, 200, 100));
        g2d.dispose();
    }

    public Attributes addRectangle( Attributes attributes, int t, int l, int b, int r, int value) throws IOException {
        int rows = attributes.getInt( Tag.Rows, 0);
        int cols = attributes.getInt( Tag.Columns, 0);
        int samplesPerPixel =  attributes.getInt( Tag.SamplesPerPixel, 0);
        int bitsAllocated = attributes.getInt( Tag.BitsAllocated, 0);
        int bitsStored = attributes.getInt( Tag.BitsStored, 0);
        int highBit =  attributes.getInt( Tag.HighBit, 0);

        String ts = attributes.getString(Tag.TransferSyntaxUID);
        if( ts == null) throw new IllegalArgumentException( "Dicom object is not part 10: Unknown transfer syntax.");
        boolean isBigEndian = ( UID.ExplicitVRBigEndianRetired.equals( ts));
        isBigEndian = true;
        VR vr = attributes.getVR( Tag.PixelData);
        // seems to always be little endian....
        byte[] bytes = attributes.getBytes( Tag.PixelData);

        // java bbuf is 4 bytes, big endian
        byte[] bbuf = ByteBuffer.allocate( Integer.BYTES).putInt(value).array();
        for( int irow = t; irow < b; irow++) {
            for( int icol = l; icol < r; icol++) {
                int i = 0;
                if( isBigEndian) {
                    switch( bitsAllocated) {
                        case 16:
                            i = 2 * (irow * cols + icol);
                            bytes[i + 1] = bbuf[Integer.BYTES - 1];
                            bytes[i] = bbuf[Integer.BYTES - 2];
//                    bytes[i] = bbuf[Integer.BYTES - 1];
//                    bytes[i + 1] = bbuf[Integer.BYTES - 2];
                            break;
                        case 8:
                            i = irow * cols + icol;
                            bytes[i] = bbuf[Integer.BYTES - 1];
                            break;
                        default:
                            System.out.println( "Unexpected bits allocated: " + bitsAllocated);
                            break;
                    }
                }
                else {
                    // if dicom is little endian
                    bytes[i] = bbuf[Integer.BYTES - 1];
                    bytes[i + 1] = bbuf[Integer.BYTES - 2];
                }
            }
        }

        attributes.setValue( Tag.PixelData, vr, bytes);
        return attributes;
    }

    private BufferedImage readImage(ImageInputStream iis, int frame) throws IOException {
        imageReader.setInput(iis);
        return imageReader.read(frame-1, readParam());
    }

    private void writeImage(ImageOutputStream ios, BufferedImage bi) throws IOException {
        imageWriter.setOutput(ios);
        ImageWriteParam imageWriteParam = imageWriter.getDefaultWriteParam();
        imageWriter.write(null, new IIOImage(bi, null, null), imageWriteParam);
    }

    private ImageReadParam readParam() {
        DicomImageReadParam param =
                (DicomImageReadParam) imageReader.getDefaultReadParam();
//        param.setWindowCenter(windowCenter);
//        param.setWindowWidth(windowWidth);
//        param.setAutoWindowing(autoWindowing);
//        param.setWindowIndex(windowIndex);
//        param.setVOILUTIndex(voiLUTIndex);
//        param.setPreferWindow(preferWindow);
//        param.setPresentationState(prState);
//        param.setOverlayActivationMask(overlayActivationMask);
//        param.setOverlayGrayscaleValue(overlayGrayscaleValue);
        return param;
    }


}
