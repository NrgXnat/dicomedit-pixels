package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.*;
import org.dcm4che3.imageio.codec.BytesWithImageImageDescriptor;
import org.dcm4che3.imageio.codec.ImageDescriptor;
import org.dcm4che3.imageio.codec.ImageWriterFactory;
import org.dcm4che3.imageio.codec.ImageWriterFactory.ImageWriterParam;
import org.dcm4che3.imageio.plugins.dcm.DicomMetaData;
import org.dcm4che3.io.DicomOutputStream;
import org.nrg.dicom.dicomedit.pixels.PixelEditHandler;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.weasis.opencv.op.ImageProcessor;

import javax.imageio.IIOImage;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Arrays;


public class BufferedImagePixelEditHandler implements PixelEditHandler {
    private static final ElementDictionary dict = ElementDictionary.getStandardElementDictionary();
    private static final Logger logger = LoggerFactory.getLogger(BufferedImagePixelEditHandler.class);

    @Override
    public boolean handles( String shape, String shapeProperties, String algorithm, String algorithmProperties, DicomObjectI dicomObject) {
        boolean knownShape = "RECTANGLE".equals( shape != null? shape.trim().toUpperCase(): "");
        boolean knownAlogorithm = "SOLID".equals( algorithm != null? algorithm.trim().toUpperCase(): "");
        return knownShape && knownAlogorithm;
    }

    @Override
    public void apply(String shape, String shapeProperties, String algorithm, String algorithmProperties, DicomObjectI dicomObject) throws Exception {

    }

    public void process(String shape, String shapeProperties, String algorithm, String algorithmProperties, ImageReader reader) throws Exception {

        int l = 100;
        int t = 100;
        int r = 200;
        int b = 200;
        int v = 100;
        String dstImageFile = "/tmp/bi-out.dcm";

        BufferedImage bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes ds = metadata.getAttributes();
        ImageDescriptor id = new ImageDescriptor( ds);

        Attributes fmi = metadata.getFileMetaInformation();

        Rectangle2D rect = new Rectangle2D.Float(100, 100, 200, 100);
        BufferedImage dst_bi = ImageProcessor.drawShape(bi, rect, Color.GRAY);

        String tsuid = fmi.getString(Tag.TransferSyntaxUID, UID.ExplicitVRLittleEndian);
        ImageWriterParam compressorParam = ImageWriterFactory.getImageWriterParam(tsuid);
        if (compressorParam != null) {
            ImageWriter imageWriter = ImageWriterFactory.getImageWriter(compressorParam);
            try (DicomOutputStream dos = new DicomOutputStream(new BufferedOutputStream(new FileOutputStream(dstImageFile)), tsuid);
                 ExtMemoryCacheImageOutputStream ios = new ExtMemoryCacheImageOutputStream(new ImageDescriptor(ds))) {
                dos.writeDataset(fmi, ds);
                dos.writeHeader(Tag.PixelData, VR.OB, -1);
                dos.writeHeader(Tag.Item, null, 0);
                imageWriter.setOutput(ios);
                imageWriter.write(null, new IIOImage(dst_bi, null, null), imageWriter.getDefaultWriteParam());
                int streamLength = (int) ios.getStreamPosition();
                if ((streamLength & 1) != 0)
                    ios.write(0);
                dos.writeHeader(Tag.Item, null, streamLength);
                ios.setOutputStream(dos);
                ios.flush();
                dos.writeHeader(Tag.SequenceDelimitationItem, null, 0);
            }
        } else {
            System.out.println( "ts: " + UID.nameOf( ds.getString( Tag.TransferSyntaxUID)));
            System.out.println( "rows: " + ds.getString( Tag.Rows) + " cols: " + ds.getString( Tag.Columns));
            System.out.println("samples per pixel: " + ds.getString( Tag.SamplesPerPixel));
            System.out.println("bits allocated: " + ds.getString( Tag.BitsAllocated));
            System.out.println("bits stored: " + ds.getString( Tag.BitsStored));
            System.out.println("high bit: " + ds.getString( Tag.HighBit));
            System.out.println(" " + ds.getString( "CAP WR", 0x00771001));

            // The byte buffer is from an existing dicom image so should always be even length.
            byte[] bytes = ((DataBufferByte) dst_bi.getData().getDataBuffer()).getData();

            ds.setValue(Tag.PixelData, VR.OB, bytes);

//            ImageWriter imageWriter = ImageWriterFactory.getImageWriter(compressorParam);
            try (DicomOutputStream dos = new DicomOutputStream(new BufferedOutputStream(new FileOutputStream(dstImageFile)), tsuid)) {
                dos.writeDataset(fmi, ds);
                dos.writeHeader(Tag.PixelData, VR.OB, -1);
                dos.writeHeader(Tag.Item, null, 0);
//                imageWriter.setOutput(ios);
//                imageWriter.write(null, new IIOImage(dst_bi, null, null), imageWriter.getDefaultWriteParam());
//                int streamLength = (int) ios.getStreamPosition();
//                if ((streamLength & 1) != 0)
//                    ios.write(0);
//                dos.writeHeader(Tag.Item, null, streamLength);
//                ios.setOutputStream(dos);
//                ios.flush();
                dos.writeHeader(Tag.SequenceDelimitationItem, null, 0);
            }
        }
    }

    static final class ExtMemoryCacheImageOutputStream extends MemoryCacheImageOutputStream implements BytesWithImageImageDescriptor {

        private final ExtFilterOutputStream stream;
        private final ImageDescriptor imageDescriptor;

        public ExtMemoryCacheImageOutputStream(ImageDescriptor imageDescriptor) {
            this(new ExtFilterOutputStream(), imageDescriptor);
        }

        private ExtMemoryCacheImageOutputStream(ExtFilterOutputStream stream, ImageDescriptor imageDescriptor) {
            super(stream);
            this.stream = stream;
            this.imageDescriptor = imageDescriptor;
        }

        public void setOutputStream(OutputStream stream) {
            this.stream.setOutputStream(stream);
        }

        @Override
        public ImageDescriptor getImageDescriptor() {
            return imageDescriptor;
        }

        @Override
        public ByteBuffer getBytes() throws IOException {
            byte[] array = new byte[8192];
            int length = 0;
            int read;
            while ((read = this.read(array, length, array.length - length)) > 0) {
                if ((length += read) == array.length)
                    array = Arrays.copyOf(array, array.length << 1);
            }
            return ByteBuffer.wrap(array, 0, length);
        }

        @Override
        public void flushBefore(long pos) throws IOException {
            if (stream.getOutputStream() != null)
                super.flushBefore(pos);
        }
    }

    static final class ExtFilterOutputStream extends FilterOutputStream {

        public ExtFilterOutputStream() {
            super(null);
        }

        public OutputStream getOutputStream() {
            return super.out;
        }

        public void setOutputStream(OutputStream out) {
            super.out = out;
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            out.write(b, off, len);
        }
    }

}
