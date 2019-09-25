package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.*;
import org.dcm4che3.imageio.codec.ImageDescriptor;
import org.dcm4che3.imageio.codec.Transcoder;
import org.dcm4che3.imageio.codec.TransferSyntaxType;
import org.dcm4che3.io.DicomEncodingOptions;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.nrg.dicom.mizer.exceptions.MizerException;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.weasis.opencv.op.ImageProcessor;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.*;
import java.io.*;
import java.nio.file.Files;

/**
 * A PixelEditHandler that writes solid rectangular regions into images. It does a lot of streaming intermediate
 * results to and from disk.
 *
 */
public class DiskBufferedPixelEditHandler extends SimpleRectanglePixelEditHandler {
    private static final ElementDictionary dict = ElementDictionary.getStandardElementDictionary();
    private static final Logger logger = LoggerFactory.getLogger( DiskBufferedPixelEditHandler.class);

    private Attributes fmi;
    private Attributes dataset;

    public DiskBufferedPixelEditHandler() {
        fmi = new Attributes();
        dataset = new Attributes();
    }

    @Override
    public void process(Rectangle2D rect, Color color, DicomObjectI dobj) throws MizerException {
        try {
            load( dobj);

            transcode();

            edit( rect, color);

            update( dobj);
        }
        catch( Exception e) {
            throw new MizerException("Error editing rectangular pixel region.", e);
        }
    }

    /**
     * Convert from DicomObjectI objects to dcm4che3 objects.
     *
     * @param dobj
     * @throws IOException
     * @throws MizerException
     */
    public void load( DicomObjectI dobj) throws IOException, MizerException {
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try (OutputStream os = new FileOutputStream(tmpFile)) {
            dobj.write(os);
        }

        try( DicomInputStream dis = new DicomInputStream( new FileInputStream( tmpFile))) {
            fmi = dis.readFileMetaInformation();
            dataset = dis.readDataset( -1, -1);
        }
        tmpFile.delete();
    }

    /**
     * Update the DicomObjectI attributes that were modified by this processing.
     *
     * @param dobj The DicomObjectI to be modified.
     * @throws Exception
     */
    public void update( DicomObjectI dobj) throws Exception {

        String oldTransferSyntax = dobj.getString( Tag.TransferSyntaxUID);
        String newTransferSyntax = fmi.getString( Tag.TransferSyntaxUID);
        logger.debug("transferSyntax newValue: " + newTransferSyntax + " oldValue: " + oldTransferSyntax);
        dobj.putString( Tag.TransferSyntaxUID, newTransferSyntax);

        updateImageDescriptors( dataset, dobj);

        // Update the pixel values
        String vrString = dataset.getVR(Tag.PixelData).name();
        dobj.putBytes( Tag.PixelData, vrString, dataset.getBytes(Tag.PixelData));
    }

    private final int[] imageDescriptorTags = {
        Tag.Rows,
        Tag.Columns,
        Tag.SamplesPerPixel,
        Tag.PhotometricInterpretation,
        Tag.BitsAllocated,
        Tag.BitsStored,
        Tag.PixelRepresentation,
        Tag.PlanarConfiguration,
        Tag.BodyPartExamined,
        Tag.NumberOfFrames
    };

    private void updateImageDescriptors( Attributes attributes, DicomObjectI dobj) throws Exception {
        Attributes ds = new Attributes(dataset.bigEndian());
        for( int tag: imageDescriptorTags) {
            if( attributes.contains( tag)) {
                ds.setValue(tag, attributes.getVR(tag), attributes.getValue(tag));
            }
        }
        updateModified( ds, dobj);
    }

    /**
     * Iterate through attributes, updating corresponding DicomObjectI attributes whose values differ.
     * Does not recurse into sequences.
     *
     * @param attributes Dicom attributes with updated values.
     * @param dobj DicomObjectI whose attributes need updating.
     * @throws Exception
     */
    private void updateModified( Attributes attributes, DicomObjectI dobj) throws Exception {
        Attributes.Visitor visitor = new Attributes.Visitor() {
            @Override
            public boolean visit(Attributes attrs, int tag, VR vr, Object value) throws Exception {
                if( ! VR.SQ.equals(vr)) {
                    String newValue = (value == Value.NULL)? "": vr.toStrings(value, attrs.bigEndian(), attrs.getSpecificCharacterSet(vr)).toString();
                    String oldValue = dobj.getString( tag);
                    if (tag != Tag.PixelData) {
                        String tagString = Integer.toString(tag, 16);
                        logger.debug("tag: " + tagString + "vr: " + vr + " newValue: " + newValue + " oldValue: " + oldValue);
                        if( ! newValue.equals( oldValue)) {
                            dobj.putString( tag, newValue);
                        }
                    }
                }
                return true;
            }
        };
        attributes.accept( visitor, false);
    }

    public void transcode() throws IOException {
        String src_tsuid = fmi.getString( Tag.TransferSyntaxUID);
        File preTmpFile = Files.createTempFile( "de.pre", "dcm").toFile();
        src_tsuid = TransferSyntaxType.forUID(src_tsuid).isPixeldataEncapsulated()? src_tsuid: UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream( new FileOutputStream(preTmpFile), src_tsuid)) {
            dos.writeDataset(fmi, dataset);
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

    public void edit( Rectangle2D rect, Color color) throws IOException {
        System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
        ClassLoader loader = DiskBufferedPixelEditHandler.class.getClassLoader();

        ImageDescriptor imageDescriptor = new ImageDescriptor( dataset);
        String ts_uid = fmi.getString( Tag.TransferSyntaxUID);
        String ts = UID.nameOf( ts_uid);

        File preTmpFile = Files.createTempFile("de.pre", "dcm").toFile();
        ts_uid = TransferSyntaxType.forUID(ts_uid).isPixeldataEncapsulated() ? ts_uid : UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream(new FileOutputStream(preTmpFile), ts_uid)) {
            dos.writeDataset(fmi, dataset);
        }

        ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
        DicomInputStream dicomStream = new DicomInputStream(new FileInputStream(preTmpFile));
        reader.setInput(dicomStream);

        int nFrames = imageDescriptor.getFrames();
        int iFrame = 1;

        int bufferSize = imageDescriptor.getFrameLength();
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream( bufferSize); DicomOutputStream dos = new DicomOutputStream( bos, ts_uid)) {
            do {
                BufferedImage bi = reader.read(iFrame - 1);
//                BufferedImage dst_bi = ImageProcessor.drawShape(bi, rect, color);
                BufferedImage dst_bi = bi;

                writeFrame( dst_bi, dos);

                iFrame++;
            } while (iFrame <= nFrames);

            dataset.setBytes( Tag.PixelData, dataset.getVR(Tag.PixelData), bos.toByteArray());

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
}
