package org.nrg.dicom.blankPixelData;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.dcm4che3.data.*;
import org.dcm4che3.imageio.codec.BytesWithImageImageDescriptor;
import org.dcm4che3.imageio.codec.ImageDescriptor;
import org.dcm4che3.imageio.codec.ImageWriterFactory;
import org.dcm4che3.imageio.codec.ImageWriterFactory.ImageWriterParam;
import org.dcm4che3.imageio.plugins.dcm.DicomMetaData;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.weasis.opencv.op.ImageProcessor;


public class ImageProcessing {
    private static final ElementDictionary dict = ElementDictionary.getStandardElementDictionary();

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.out.println("Missing input and output dicom file args.");
            System.exit(1);
        }
        System.load("/opt/dcm4che/dcm4che-5.18.0/lib/macosx-x86_64/libopencv_java.jnilib");
        ImageProcessing ip = new ImageProcessing();
        ip.process(new File(args[0]), new File(args[1]));
    }

    public void process(File srcImageFile, File dstImageFile) throws IOException {

        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
        DicomInputStream dicomStream = new DicomInputStream(srcImageFile);
        reader.setInput(dicomStream);
        BufferedImage bi = reader.read(0, reader.getDefaultReadParam());
        DicomMetaData metadata = (DicomMetaData) reader.getStreamMetadata();
        Attributes ds = metadata.getAttributes();
        Attributes fmi = metadata.getFileMetaInformation();

        Rectangle2D shape = new Rectangle2D.Float(0, 0, 200, 100);
        BufferedImage dst_bi = ImageProcessor.drawShape(bi, shape, Color.RED);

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
            Attributes attributes = read(srcImageFile.toPath());
            System.out.println( "ts: " + UID.nameOf( attributes.getString( Tag.TransferSyntaxUID)));
            System.out.println( "rows: " + attributes.getString( Tag.Rows) + " cols: " + attributes.getString( Tag.Columns));
            System.out.println("samples per pixel: " + attributes.getString( Tag.SamplesPerPixel));
            System.out.println("bits allocated: " + attributes.getString( Tag.BitsAllocated));
            System.out.println("bits stored: " + attributes.getString( Tag.BitsStored));
            System.out.println("high bit: " + attributes.getString( Tag.HighBit));
            System.out.println(" " + attributes.getString( "CAP WR", 0x00771001));

            addRectangle( attributes, 100,100, 200, 200, 0);

            write( attributes, dstImageFile.toPath());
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

    public Attributes read(Path path) throws IOException {
        try (DicomInputStream din = new DicomInputStream(path.toFile())) {
            String ts = din.getTransferSyntax();
            Attributes attributes = din.readDataset(-1, -1);
            attributes.setString(Tag.TransferSyntaxUID, dict.vrOf(Tag.TransferSyntaxUID), ts);
            return attributes;
        }
    }

    public void write( Attributes dobj, Path path) throws IOException {
        Path parent = path.getParent();
        if( parent == null) {
            Files.createDirectories(path.getParent());
        }
        try (DicomOutputStream dos = new DicomOutputStream( path.toFile())) {
            Attributes fmi = Attributes.createFileMetaInformation( dobj.getString(Tag.SOPInstanceUID),
                    dobj.getString(Tag.SOPClassUID),
                    dobj.getString(Tag.TransferSyntaxUID, UID.ExplicitVRLittleEndian));
            dos.writeDataset(fmi, dobj);
        }
    }

    public Attributes addRectangle(Attributes attributes, int t, int l, int b, int r, int value) throws IOException {
        int rows = attributes.getInt(Tag.Rows, 0);
        int cols = attributes.getInt(Tag.Columns, 0);
        int samplesPerPixel = attributes.getInt(Tag.SamplesPerPixel, 0);
        int bitsAllocated = attributes.getInt(Tag.BitsAllocated, 0);
        int bitsStored = attributes.getInt(Tag.BitsStored, 0);
        int highBit = attributes.getInt(Tag.HighBit, 0);

        String ts = attributes.getString(Tag.TransferSyntaxUID);
        if (ts == null) throw new IllegalArgumentException("Dicom object is not part 10: Unknown transfer syntax.");
        boolean isBigEndian = (UID.ExplicitVRBigEndianRetired.equals(ts));
        isBigEndian = true;
        VR vr = attributes.getVR(Tag.PixelData);
        // seems to always be little endian....
        byte[] bytes = attributes.getBytes(Tag.PixelData);

        // java bbuf is 4 bytes, big endian
        byte[] bbuf = ByteBuffer.allocate(Integer.BYTES).putInt(value).array();
        for (int irow = t; irow < b; irow++) {
            for (int icol = l; icol < r; icol++) {
                int i = 0;
                if (isBigEndian) {
                    switch (bitsAllocated) {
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
                            System.out.println("Unexpected bits allocated: " + bitsAllocated);
                            break;
                    }
                } else {
                    // if dicom is little endian
                    bytes[i] = bbuf[Integer.BYTES - 1];
                    bytes[i + 1] = bbuf[Integer.BYTES - 2];
                }
            }
        }

        attributes.setValue(Tag.PixelData, vr, bytes);
        return attributes;
    }

}
