package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.imageio.codec.ImageDescriptor;
import org.dcm4che3.imageio.codec.Transcoder;
import org.dcm4che3.imageio.codec.TransferSyntaxType;
import org.dcm4che3.io.DicomEncodingOptions;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.weasis.opencv.op.ImageProcessor;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.*;
import java.io.*;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class Decompressor {

    private Attributes fmi;
    private Attributes dataset;

    public Decompressor() {
        fmi = new Attributes();
        dataset = new Attributes();
    }

    public static void main(String[] args) {
        Decompressor decompressor = new Decompressor();

        Map<String, String> testdata = new HashMap<>();
        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                decompressor.transcode(src, dst);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void transcode( File src, File dst) throws IOException {

        try (Transcoder transcoder = new Transcoder(src)) {
            transcoder.setIncludeFileMetaInformation( true);
            transcoder.setRetainFileMetaInformation( false);
            transcoder.setEncodingOptions( DicomEncodingOptions.DEFAULT);
            String tsuid = UID.ExplicitVRLittleEndian;
            TransferSyntaxType tstype = TransferSyntaxType.forUID( tsuid);
            transcoder.setDestinationTransferSyntax(tsuid);
//            if (tstype.isPixeldataEncapsulated())
//                transcoder.setCompressParams(params.toArray(new Property[params.size()]));

            transcoder.transcode(new Transcoder.Handler(){
                @Override
                public OutputStream newOutputStream(Transcoder transcoder, Attributes dataset) throws IOException {
                    return new FileOutputStream(dst);
                }
            });
        } catch (Exception e) {
            Files.delete(dst.toPath());
            throw e;
        }
    }

    public Attributes transcode( Attributes fmi, Attributes dataset) throws IOException {

        String srcTransferSyntax = UID.ExplicitVRBigEndianRetired;
        String dstTransferSyntax = UID.ExplicitVRLittleEndian;
        try (MyTranscoder transcoder = new MyTranscoder( dataset, srcTransferSyntax, dstTransferSyntax)) {
            transcoder.setIncludeFileMetaInformation( true);
            transcoder.setRetainFileMetaInformation( false);

            return transcoder.transcode();
        }
    }

    public void transcodetmpfile( Attributes src_fmi, Attributes src_dataset) throws IOException {
        String src_tsuid = src_fmi.getString( Tag.TransferSyntaxUID);
        File preTmpFile = Files.createTempFile( "de.pre", "dcm").toFile();
        src_tsuid = TransferSyntaxType.forUID(src_tsuid).isPixeldataEncapsulated()? src_tsuid: UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream( new FileOutputStream(preTmpFile), src_tsuid)) {
            dos.writeDataset(src_fmi, src_dataset);
        }

        File postTmpFile = Files.createTempFile( "de.post", "dcm").toFile();

        try (Transcoder transcoder = new Transcoder( new DicomInputStream( new FileInputStream( preTmpFile)))) {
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

        try ( DicomInputStream dis = new DicomInputStream( postTmpFile)) {
            fmi = dis.readFileMetaInformation();
            dataset = dis.readDataset( -1, -1);
        }

        preTmpFile.delete();
        postTmpFile.delete();
    }

    public Attributes getDataset() {
        return dataset;
    }

    public Attributes getFmi() {
        return fmi;
    }

    public void edit( Attributes fmi, Attributes ds) throws IOException {
        System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
        ClassLoader loader = Decompressor.class.getClassLoader();

        ImageDescriptor imageDescriptor = new ImageDescriptor( ds);
        String ts_uid = fmi.getString( Tag.TransferSyntaxUID);
        String ts = UID.nameOf( ts_uid);

        File preTmpFile = Files.createTempFile("de.pre", "dcm").toFile();
        ts_uid = TransferSyntaxType.forUID(ts_uid).isPixeldataEncapsulated() ? ts_uid : UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream(new FileOutputStream(preTmpFile), ts_uid)) {
            dos.writeDataset(fmi, ds);
        }

        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
        DicomInputStream dicomStream = new DicomInputStream(new FileInputStream(preTmpFile));
        reader.setInput(dicomStream);

        Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);

        int nFrames = imageDescriptor.getFrames();
        int iFrame = 1;

        int bufferSize = imageDescriptor.getFrameLength();
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream( bufferSize); DicomOutputStream dos = new DicomOutputStream( bos, ts_uid)) {
            do {
                BufferedImage bi = reader.read(iFrame - 1);
                BufferedImage dst_bi = ImageProcessor.drawShape(bi, rect, Color.GRAY);
//                BufferedImage dst_bi = bi;

                writeFrame( dst_bi, dos);

                iFrame++;
            } while (iFrame <= nFrames);

            ds.setBytes( Tag.PixelData, ds.getVR(Tag.PixelData), bos.toByteArray());

            preTmpFile.delete();
        }

    }

   private void writeFrame( BufferedImage bi, DicomOutputStream dos) throws IOException {
        WritableRaster raster = bi.getRaster();
        SampleModel sm = raster.getSampleModel();
        DataBuffer db = raster.getDataBuffer();
        switch (db.getDataType()) {
            case DataBuffer.TYPE_BYTE:
                write(sm, ((DataBufferByte) db).getBankData(), dos);
                break;
            case DataBuffer.TYPE_USHORT:
                write(sm, ((DataBufferUShort) db).getData(), dos);
                break;
            case DataBuffer.TYPE_SHORT:
                write(sm, ((DataBufferShort) db).getData(), dos);
                break;
            case DataBuffer.TYPE_INT:
                write(sm, ((DataBufferInt) db).getData(), dos);
                break;
            default:
                throw new UnsupportedOperationException("Unsupported Datatype: " + db.getDataType());
        }
    }

    private void write(SampleModel sm, byte[][] bankData, DicomOutputStream dos) throws IOException {
        int h = sm.getHeight();
        int w = sm.getWidth();
        ComponentSampleModel csm = (ComponentSampleModel) sm;
        int len = w * csm.getPixelStride();
        int stride = csm.getScanlineStride();
        if (csm.getBandOffsets()[0] != 0)
            bgr2rgb(bankData[0]);
        for (byte[] b : bankData)
            for (int y = 0, off = 0; y < h; ++y, off += stride)
                dos.write(b, off, len);
    }

    private static void bgr2rgb(byte[] bs) {
        for (int i = 0, j = 2; j < bs.length; i += 3, j += 3) {
            byte b = bs[i];
            bs[i] = bs[j];
            bs[j] = b;
        }
    }

    private void write(SampleModel sm, short[] data, DicomOutputStream dos) throws IOException {
        int h = sm.getHeight();
        int w = sm.getWidth();
        int stride = ((ComponentSampleModel) sm).getScanlineStride();
        byte[] b = new byte[w * 2];
        for (int y = 0; y < h; ++y) {
            for (int i = 0, j = y * stride; i < b.length;) {
                short s = data[j++];
                b[i++] = (byte) s;
                b[i++] = (byte) (s >> 8);
            }
            dos.write(b);
        }
    }

    private void write(SampleModel sm, int[] data, DicomOutputStream dos) throws IOException {
        int h = sm.getHeight();
        int w = sm.getWidth();
        int stride = ((SinglePixelPackedSampleModel) sm).getScanlineStride();
        byte[] b = new byte[w * 3];
        for (int y = 0; y < h; ++y) {
            for (int i = 0, j = y * stride; i < b.length;) {
                int s = data[j++];
                b[i++] = (byte) (s >> 16);
                b[i++] = (byte) (s >> 8);
                b[i++] = (byte) s;
            }
            dos.write(b);
        }
    }

    public void editold( Attributes src_fmi, Attributes src_dataset) throws IOException {
        System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
        ClassLoader loader = Decompressor.class.getClassLoader();

        String src_tsuid = src_fmi.getString(Tag.TransferSyntaxUID);
        File preTmpFile = Files.createTempFile("de.pre", "dcm").toFile();
        src_tsuid = TransferSyntaxType.forUID(src_tsuid).isPixeldataEncapsulated() ? src_tsuid : UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream(new FileOutputStream(preTmpFile), src_tsuid)) {
            dos.writeDataset(src_fmi, src_dataset);
        }

        File postTmpFile = Files.createTempFile("de.post", "dcm").toFile();

        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
        DicomInputStream dicomStream = new DicomInputStream(new FileInputStream(preTmpFile));
        reader.setInput(dicomStream);

        Rectangle2D rect = new Rectangle2D.Float(100, 100, 200, 100);

        for (int iFrame = 1; iFrame <= getNumberOfFrames( src_dataset); iFrame++) {

            BufferedImage bi = reader.read(iFrame-1);
            BufferedImage dst_bi = ImageProcessor.drawShape(bi, rect, Color.GRAY);


            byte[] pixelBuffer = src_dataset.getBytes(Tag.PixelData);

            byte[] bytes = ((DataBufferByte) bi.getData().getDataBuffer()).getData();

            System.out.println( pixelBuffer.length + " " + bytes.length);

            PrintStream ps = new PrintStream("/tmp/foo.txt");
            for( int i = 0; i < bytes.length; i++) {
                if( bytes[i] != pixelBuffer[i])
                    ps.println( i + ": " + pixelBuffer[i] + ", " + bytes[i]);
            }
//            ByteArrayInputStream bais = new ByteArrayInputStream(pixelBuffer);
//
//            for (int nFrame = 1; nFrame < getNumberOfFrames(ds); nFrame++) {
//                BufferedImage bi = reader.read(nFrame, reader.getDefaultReadParam());
//                BufferedImage dst_bi = ImageProcessor.drawShape(bi, rect, Color.GRAY);
//
//                // The byte buffer is from an existing dicom image so should always be even length.
//                byte[] bytes = ((DataBufferByte) dst_bi.getData().getDataBuffer()).getData();
//
//
//                ds.setValue(Tag.PixelData, VR.OB, bytes);
//
////            ImageWriter imageWriter = ImageWriterFactory.getImageWriter(compressorParam);
//                try (DicomOutputStream dos = new DicomOutputStream(new BufferedOutputStream(new FileOutputStream(dstImageFile)), tsuid)) {
//                    dos.writeDataset(fmi, ds);
//                    dos.writeHeader(Tag.PixelData, VR.OB, -1);
//                    dos.writeHeader(Tag.Item, null, 0);
////                imageWriter.setOutput(ios);
////                imageWriter.write(null, new IIOImage(dst_bi, null, null), imageWriter.getDefaultWriteParam());
////                int streamLength = (int) ios.getStreamPosition();
////                if ((streamLength & 1) != 0)
////                    ios.write(0);
////                dos.writeHeader(Tag.Item, null, streamLength);
////                ios.setOutputStream(dos);
////                ios.flush();
//                    dos.writeHeader(Tag.SequenceDelimitationItem, null, 0);
//
//                }
//            }
        }
    }

    public boolean isMultiFrame( Attributes attributes) {
        return attributes.contains( Tag.NumberOfFrames);
    }

    public int getNumberOfFrames( Attributes attributes) {
        return attributes.getInt( Tag.NumberOfFrames, 1);
    }

    public Attributes transcodeold(Attributes fmi, Attributes dataset) throws IOException {

        try (Transcoder transcoder = new Transcoder( getDicomInputStream( fmi, dataset))) {
            transcoder.setIncludeFileMetaInformation( true);
            transcoder.setRetainFileMetaInformation( false);
            transcoder.setEncodingOptions( DicomEncodingOptions.DEFAULT);
            String tsuid = UID.ExplicitVRLittleEndian;
            TransferSyntaxType tstype = TransferSyntaxType.forUID( tsuid);
            transcoder.setDestinationTransferSyntax(tsuid);
//            if (tstype.isPixeldataEncapsulated())
//                transcoder.setCompressParams(params.toArray(new Property[params.size()]));

            PipedInputStream pis = new PipedInputStream();
            DicomInputStream disp = new DicomInputStream( pis, tsuid);

            Thread transcodeThread = new Thread(
                    new Runnable() {
                        @Override
                        public void run() {
                            try {
                                transcoder.transcode(new Transcoder.Handler() {
                                    @Override
                                    public OutputStream newOutputStream(Transcoder transcoder, Attributes dataset) throws IOException {
                                        return new DicomOutputStream(new PipedOutputStream(pis), fmi.getString(Tag.TransferSyntaxUID));
                                    }
                                });
//                                transcoder.close();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }
            );
            transcodeThread.setName("transcodeThread");
            transcodeThread.start();

//            Attributes newFmi = disp.readFileMetaInformation();
            Attributes newDataset = disp.readDataset( -1, -1);

            return newDataset;
        }
    }

    public Attributes transcodeolder( Attributes fmi, Attributes dataset) throws IOException {

        try (Transcoder transcoder = new Transcoder( getDicomInputStream( fmi, dataset))) {
            transcoder.setIncludeFileMetaInformation( true);
            transcoder.setRetainFileMetaInformation( false);
            transcoder.setEncodingOptions( DicomEncodingOptions.DEFAULT);
            String tsuid = UID.ExplicitVRLittleEndian;
            TransferSyntaxType tstype = TransferSyntaxType.forUID( tsuid);
            transcoder.setDestinationTransferSyntax(tsuid);
//            if (tstype.isPixeldataEncapsulated())
//                transcoder.setCompressParams(params.toArray(new Property[params.size()]));

            final Attributes[] fmi_dst = new Attributes[1];
            final Attributes[] dataset_dst = new Attributes[1];

            transcoder.transcode(new Transcoder.Handler(){
                @Override
                public OutputStream newOutputStream(Transcoder transcoder, Attributes dataset) throws IOException {
                    PipedInputStream pis = new PipedInputStream();
                    DicomInputStream dis = new DicomInputStream( pis);
//                    fmi_dst[0] = dis.readFileMetaInformation();
                    dataset_dst[0] = dis.readDataset(-1,-1);

                    new Thread(
                            new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        fmi_dst[0] = dis.readFileMetaInformation();
                                        dataset_dst[0] = dis.readDataset( -1, -1);
                                    } catch (IOException e) {
                                        e.printStackTrace();
                                    }
                                    finally {
                                        if( pis != null) try { pis.close();} catch( IOException ignore) {}
                                        if( dis != null) try { dis.close();} catch( IOException ignore) {}
                                    }
                                }
                            }
                    ).start();

                    return new DicomOutputStream( new PipedOutputStream( pis), fmi.getString( Tag.TransferSyntaxUID));
//                    return new PipedOutputStream( pis);
                }
            });
            return dataset_dst[0];
        }
    }

    public DicomInputStream getDicomInputStream( Attributes fmi, Attributes dataset) throws IOException {

        PipedOutputStream pos = new PipedOutputStream();
        String tsuid = fmi.getString( Tag.TransferSyntaxUID);
        DicomOutputStream dos = new DicomOutputStream( pos, tsuid);

        PipedInputStream pis = new PipedInputStream( pos);
        Thread readThread = new Thread(
                new Runnable() {
                    @Override
                    public void run() {
                        try {
                            dos.writeDataset( fmi, dataset);
//                            dataset.writeTo( dos);
                            dos.flush();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
//                        finally {
//                            if( pos != null) try { pos.close();} catch( IOException ignore) {}
//                            if( dos != null) try { dos.close();} catch( IOException ignore) {}
//                        }
                    }
                }
        );
        readThread.setName("readThread");
        readThread.start();

        return new DicomInputStream( pis, tsuid);
    }

    public void decompress( File src, File dst) throws IOException {

        DicomInputStream dis = new DicomInputStream( src);
        Attributes fmi = dis.readFileMetaInformation();
        Attributes dataset = dis.readDataset(-1, -1);

        String tsuid = fmi.getString(Tag.TransferSyntaxUID);
        org.dcm4che3.imageio.codec.Decompressor decompressor = new org.dcm4che3.imageio.codec.Decompressor( dataset, tsuid);

        decompressor.decompress();

//        decompressor.writeTo( );

    }
}
