package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.Attributes;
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
import java.awt.image.Raster;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

public class ImageValidator {
    private static final Logger logger = LoggerFactory.getLogger( ImageValidator.class);


    public boolean validate( File src, File dst, Rectangle2D rect) throws IOException {
        boolean valid = true;

        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
        File srcFile = null, dstFile = null;
        try {
            srcFile = transcode(src);
            DicomInputStream dicomStream = new DicomInputStream(srcFile);
            reader.setInput(dicomStream);
            BufferedImage src_bi = reader.read(0, reader.getDefaultReadParam());
            DicomMetaData src_metadata = (DicomMetaData) reader.getStreamMetadata();
            Attributes src_ds = src_metadata.getAttributes();

            dstFile = transcode(dst);
            dicomStream = new DicomInputStream(dstFile);
            reader.setInput(dicomStream);
            BufferedImage dst_bi = reader.read(0, reader.getDefaultReadParam());
            DicomMetaData dst_metadata = (DicomMetaData) reader.getStreamMetadata();
            Attributes dst_ds = dst_metadata.getAttributes();

            valid = (validatePixels(src_ds, src_bi.getData(), dst_ds, dst_bi.getData(), rect)) && valid;

            return valid;
        }
        finally {
            if( srcFile != null) {srcFile.delete();}
            if( dstFile != null) {dstFile.delete();}
        }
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

    public boolean validatePixels(Attributes src_ds, Raster srcRaster, Attributes dst_ds, Raster dstRaster, Rectangle2D rect) throws IOException {
        boolean isValid = true;
        ImageDescriptor id_src = new ImageDescriptor( src_ds);
        ImageDescriptor id_dst = new ImageDescriptor( dst_ds);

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
