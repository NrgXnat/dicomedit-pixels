package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.imageio.codec.ImageDescriptor;
import org.dcm4che3.imageio.codec.Transcoder;
import org.dcm4che3.imageio.codec.TransferSyntaxType;
import org.dcm4che3.imageio.plugins.dcm.DicomMetaData;
import org.dcm4che3.io.DicomEncodingOptions;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.Raster;
import java.io.*;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.file.Files;

public class ImageValidator {
    private BufferedImage src_bi;
    private BufferedImage dst_bi;
    private static final Logger logger = LoggerFactory.getLogger( ImageValidator.class);

    private int src_rows;
    private int src_cols;
    private int dst_rows;
    private int dst_cols;

    public ImageValidator( File src, File dst) throws IOException {
        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();

        DicomInputStream dicomStream = new DicomInputStream( src);
        reader.setInput(dicomStream);
        this.src_bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData src_metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes src_ds = src_metadata.getAttributes();
        Attributes src_fmi = src_metadata.getFileMetaInformation();

        dicomStream = new DicomInputStream( dst);
        reader.setInput(dicomStream);
        this.dst_bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData dst_metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes dst_ds = src_metadata.getAttributes();
        Attributes dst_fmi = src_metadata.getFileMetaInformation();

        src_rows = src_bi.getHeight();
        src_cols = src_bi.getWidth();
        dst_rows = dst_bi.getHeight();
        dst_cols = dst_bi.getWidth();
    }

    public boolean compareDimensions() {
        return src_rows == dst_rows && src_cols == dst_cols;
    }

    public boolean comparePixels() {
        long difference = 0;
        for (int y = 0; y < src_rows; y++) {
            for (int x = 0; x < src_cols; x++) {
                int rgbA = src_bi.getRGB(x, y);
                int rgbB = dst_bi.getRGB(x, y);
                if( rgbA != rgbB) {
                    System.out.println("x,y: " + x+","+y + "src_rgb=" + rgbA + " dst_rgb="+ rgbB);
                }
                int redA = (rgbA >> 16) & 0xff;
                int greenA = (rgbA >> 8) & 0xff;
                int blueA = (rgbA) & 0xff;
                int redB = (rgbB >> 16) & 0xff;
                int greenB = (rgbB >> 8) & 0xff;
                int blueB = (rgbB) & 0xff;
                difference += Math.abs(redA - redB);
                difference += Math.abs(greenA - greenB);
                difference += Math.abs(blueA - blueB);
            }
        }
        return true;
    }

    public File transcode(File src) throws IOException {

        File postTmpFile = Files.createTempFile("de.post", "dcm").toFile();

        try (Transcoder transcoder = new Transcoder(src)) {
            transcoder.setIncludeFileMetaInformation(true);
            transcoder.setRetainFileMetaInformation(false);
            transcoder.setEncodingOptions(DicomEncodingOptions.DEFAULT);
            String dst_tsuid = UID.ExplicitVRLittleEndian;
            TransferSyntaxType dst_tstype = TransferSyntaxType.forUID(dst_tsuid);
            transcoder.setDestinationTransferSyntax(dst_tsuid);

            transcoder.transcode(new Transcoder.Handler() {
                @Override
                public OutputStream newOutputStream(Transcoder transcoder, Attributes dataset) throws IOException {
                    return new DicomOutputStream(new FileOutputStream(postTmpFile), dst_tsuid);
                }
            });
        }

        return postTmpFile;
    }

    public boolean validate( File src, File dst) throws IOException {
        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();

        File srcFile = transcode(src);
        DicomInputStream dicomStream = new DicomInputStream( srcFile);
        reader.setInput( dicomStream);
        this.src_bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData src_metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes src_ds = src_metadata.getAttributes();

        File dstFile = transcode(dst);
        dicomStream = new DicomInputStream( dstFile);
        reader.setInput( dicomStream);
        this.dst_bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData dst_metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes dst_ds = dst_metadata.getAttributes();

        validatePixels( src_ds, src_bi.getData(), dst_ds, dst_bi.getData());

        return true;
    }

    public boolean validatePixels1(Attributes src_ds, DataBuffer srcDataBuffer, Attributes dst_ds, DataBuffer dstDataBuffer) throws IOException {
        boolean isValid = true;
        ImageDescriptor id_src = new ImageDescriptor( src_ds);
        ImageDescriptor id_dst = new ImageDescriptor( dst_ds);

        Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);

        if( id_src.getFrames() != id_dst.getFrames()) {
            logger.error("Number of frames differ: src = {}, dst = {}", id_src.getFrames(), id_dst.getFrames());
            isValid = false;
        }

        for( int iFrame = 0; iFrame < id_src.getFrames(); iFrame++) {
            int offset = iFrame * id_src.getFrameLength();
            for( int irow = 0; irow < id_src.getRows(); irow++) {
                for( int icol = 0; icol < id_src.getColumns(); icol++) {
                    int i = offset + irow * id_src.getColumns() + icol;
                    int srcElement = srcDataBuffer.getElem(i);
                    int dstElement = dstDataBuffer.getElem(i);
                    if( srcElement != dstElement) {
                        if( ! rect.contains(icol,irow)) {
                            logger.error("Image values differ but should not: frame={}, irow={}, icol={}, src={}, dst={}", iFrame, irow, icol, srcElement, dstElement);
                        }
                    }
                    else {
                        if( rect.contains( icol,irow)) {
                            logger.error("Image values do not differ but should: frame={}, irow={}, icol={}, src={}, dst={}", iFrame, irow, icol, srcElement, dstElement);
                        }
                    }
                }
            }
//            switch( id_dst.getBitsAllocated()) {
//                case 16:
//                    ShortBuffer sbuf = ByteBuffer.wrap( srcb, offset, id_src.getFrameLength()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
//                    ShortBuffer dbuf = ByteBuffer.wrap( dstb, offset, id_src.getFrameLength()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
//                    for( int i = 0; i < id_src.getFrameLength(); i++) {
//                        if( sbuf.get(i) != dbuf.get(i)) {
//                            logger.error( "Image values differ: frame={}, i={},  src={}, dst={}",iFrame,i,sbuf.get(i),dbuf.get(i));
//                        }
//                    }
//                    break;
//                case 8:
//                default:
//                    ByteBuffer sbbuf = ByteBuffer.wrap( srcb, offset, id_src.getFrameLength());
//                    ByteBuffer dbbuf = ByteBuffer.wrap( dstb, offset, id_src.getFrameLength());
//                    for( int i = 0; i < id_src.getFrameLength(); i++) {
//                        if( sbbuf.get(i) != dbbuf.get(i)) {
//                            logger.error( "Image values differ: frame={}, i={},  src={}, dst={}",iFrame,i,sbbuf.get(i),dbbuf.get(i));
//                        }
//                    }
//                    break;
//            }

        }



        return isValid;
    }

    public boolean validatePixels(Attributes src_ds, Raster srcRaster, Attributes dst_ds, Raster dstRaster) throws IOException {
        boolean isValid = true;
        ImageDescriptor id_src = new ImageDescriptor( src_ds);
        ImageDescriptor id_dst = new ImageDescriptor( dst_ds);

        Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);

        if( id_src.getFrames() != id_dst.getFrames()) {
            logger.error("Number of frames differ: src = {}, dst = {}", id_src.getFrames(), id_dst.getFrames());
            isValid = false;
        }

        int bands = srcRaster.getNumBands();
        int[] srcPixel = new int[bands];
        int[] dstPixel = new int[bands];
        for( int irow = 0; irow < id_src.getRows(); irow++) {
            for( int icol = 0; icol < id_src.getColumns(); icol++) {
                srcPixel = srcRaster.getPixel( icol, irow, srcPixel);
                dstPixel = dstRaster.getPixel( icol, irow, dstPixel);
                if( ! pixelsEqual( srcPixel, dstPixel)) {
                    if( ! rect.contains(icol,irow)) {
                        logger.error("Image values differ but should not: irow={}, icol={}, src={}, dst={}", irow, icol, srcPixel, dstPixel);
                    }
                }
                else {
                    if( rect.contains( icol,irow)) {
                        logger.error("Image values do not differ but should: irow={}, icol={}, src={}, dst={}", irow, icol, srcPixel, dstPixel);
                    }
                }
            }
        }

        return isValid;
    }

    private boolean pixelsEqual( int[] srcPixel, int[] dstPixel) {
        if( srcPixel != null && dstPixel != null) {
            if( srcPixel.length == dstPixel.length) {
                for( int i = 0; i < srcPixel.length; i++) {
                    if( srcPixel[i] != dstPixel[i]) {
                        return false;
                    }
                }
                return true;
            }
        }
        return false;
    }
}
