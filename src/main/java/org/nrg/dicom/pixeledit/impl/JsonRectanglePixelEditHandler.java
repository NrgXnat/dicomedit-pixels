package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.*;
import org.dcm4che3.image.PhotometricInterpretation;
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
import java.nio.ByteBuffer;
import java.nio.file.Files;

/**
 * A PixelEditHandler that writes solid rectangular regions into images.
 *
 * This implementation does a lot of streaming intermediate results to and from disk. Attempts to stream in-memory
 * datasets through the transcoder and image reader/writers had issues with the pipes closing too soon.  This is
 * cruder but more expedient in getting something working.
 *
 */
public class JsonRectanglePixelEditHandler extends JsonPixelEditHandler {
    private static final ElementDictionary dict = ElementDictionary.getStandardElementDictionary();
    private static final Logger logger = LoggerFactory.getLogger(JsonRectanglePixelEditHandler.class);

    private Attributes fmi;
    private Attributes dataset;

    public JsonRectanglePixelEditHandler() {
        fmi = new Attributes();
        dataset = new Attributes();
    }

    @Override
    public void process(JsonPixelEditHandler.HandlerProperties properties, DicomObjectI dobj) throws MizerException {
        try {
            load(dobj);

            transcode();

            for( int iRegion = 0; iRegion < properties.getNumberOfRegions(); iRegion++) {
                edit( properties.getRectangle( iRegion), properties.getColor( iRegion));
            }

            update(dobj);
        } catch (Exception e) {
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
    public void load(DicomObjectI dobj) throws IOException, MizerException {
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try (OutputStream os = new FileOutputStream(tmpFile)) {
            dobj.write(os);
        }

        try (DicomInputStream dis = new DicomInputStream(new FileInputStream(tmpFile))) {
            fmi = dis.readFileMetaInformation();
            dataset = dis.readDataset(-1, -1);
        }
        tmpFile.delete();
    }

    /**
     * Update the DicomObjectI attributes that were modified by this processing.
     *
     * @param dobj The DicomObjectI to be modified.
     * @throws Exception
     */
    public void update(DicomObjectI dobj) throws Exception {

        String oldTransferSyntax = dobj.getString(Tag.TransferSyntaxUID);
        String newTransferSyntax = fmi.getString(Tag.TransferSyntaxUID);
        logger.debug("transferSyntax newValue: " + newTransferSyntax + " oldValue: " + oldTransferSyntax);
        dobj.putString(Tag.TransferSyntaxUID, newTransferSyntax);

        updateImageDescriptors(dataset, dobj);

        // Update the pixel values
        String vrString = dataset.getVR(Tag.PixelData).name();
        dobj.putBytes(Tag.PixelData, vrString, dataset.getBytes(Tag.PixelData));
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

    private void updateImageDescriptors(Attributes attributes, DicomObjectI dobj) throws Exception {
        Attributes ds = new Attributes(dataset.bigEndian());
        for (int tag : imageDescriptorTags) {
            if (attributes.contains(tag)) {
                ds.setValue(tag, attributes.getVR(tag), attributes.getValue(tag));
            }
        }
        updateModified(ds, dobj);
    }

    /**
     * Iterate through attributes, updating corresponding DicomObjectI attributes whose values differ.
     * Does not recurse into sequences.
     *
     * @param attributes Dicom attributes with updated values.
     * @param dobj       DicomObjectI whose attributes need updating.
     * @throws Exception
     */
    private void updateModified(Attributes attributes, DicomObjectI dobj) throws Exception {
        Attributes.Visitor visitor = new Attributes.Visitor() {
            @Override
            public boolean visit(Attributes attrs, int tag, VR vr, Object value) throws Exception {
                if (!VR.SQ.equals(vr)) {
                    String newValue = (value == Value.NULL) ? "" : vr.toStrings(value, attrs.bigEndian(), attrs.getSpecificCharacterSet(vr)).toString();
                    String oldValue = dobj.getString(tag);
                    if (tag != Tag.PixelData) {
                        String tagString = Integer.toString(tag, 16);
                        logger.debug("tag: " + tagString + "vr: " + vr + " newValue: " + newValue + " oldValue: " + oldValue);
                        if (!newValue.equals(oldValue)) {
                            dobj.putString(tag, newValue);
                        }
                    }
                }
                return true;
            }
        };
        attributes.accept(visitor, false);
    }

    /**
     * Re-encode the dicom object into Explicit VR Little Endian.
     *
     * @throws IOException
     */
    public void transcode() throws IOException {
        String src_tsuid = fmi.getString(Tag.TransferSyntaxUID);
        File preTmpFile = Files.createTempFile("de.pre", "dcm").toFile();
        src_tsuid = TransferSyntaxType.forUID(src_tsuid).isPixeldataEncapsulated() ? src_tsuid : UID.ExplicitVRLittleEndian;
        try (DicomOutputStream dos = new DicomOutputStream(new FileOutputStream(preTmpFile), src_tsuid)) {
            dos.writeDataset(fmi, dataset);
        }

        File postTmpFile = Files.createTempFile("de.post", "dcm").toFile();

        try (Transcoder transcoder = new Transcoder(new DicomInputStream(new FileInputStream(preTmpFile)))) {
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

        try (DicomInputStream dis = new DicomInputStream(postTmpFile)) {
            fmi = dis.readFileMetaInformation();
            dataset = dis.readDataset(-1, -1);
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

    /**
     * Apply the changes to the pixels.
     * <p>
     * There are different methods depending on monochrome or not.
     *
     * @param rect  Rectangular region to be modified.
     * @param color Color to fill the region.
     * @throws IOException
     */
    public void edit(Rectangle2D rect, Color color) throws IOException {
        PhotometricInterpretation pmi = PhotometricInterpretation.fromString(dataset.getString(Tag.PhotometricInterpretation));
        if (pmi.isMonochrome()) {
            editMonochrome(rect, color);
        } else {
            editNotMonochrome(rect, color);
        }
    }

    /**
     * Alter pixels for images other than photometric interpretation of monochrome.
     *
     * @param rect  Rectangular region to be modified.
     * @param color Color to fill the region.
     * @throws IOException
     */
    public void editNotMonochrome(Rectangle2D rect, Color color) throws IOException {
//        System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
        System.load("/opt/dcm4che/dcm4che-5.18.1/lib/macosx-x86_64/libopencv_java.jnilib");
        ClassLoader loader = JsonRectanglePixelEditHandler.class.getClassLoader();

        // ImageProcessor/OpenCV's notion of rectangle includes the right edge and bottom edge pixels. To keep the results
        // consistent with Java's graphics, adjust the rect used by ImageProcessor.
        Rectangle2D adjustedRect = new Rectangle.Double( rect.getMinX(), rect.getMinY(), rect.getWidth()-1, rect.getHeight()-1);

        ImageDescriptor imageDescriptor = new ImageDescriptor(dataset);
        String ts_uid = fmi.getString(Tag.TransferSyntaxUID);
        String ts = UID.nameOf(ts_uid);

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
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream(bufferSize); DicomOutputStream dos = new DicomOutputStream(bos, ts_uid)) {
            do {
                BufferedImage bi = reader.read(iFrame - 1);
                BufferedImage dst_bi = ImageProcessor.drawShape(bi, adjustedRect, color);
//                BufferedImage dst_bi = bi;

                writeFrame(dst_bi, dos);

                iFrame++;
            } while (iFrame <= nFrames);

            dataset.setBytes(Tag.PixelData, dataset.getVR(Tag.PixelData), bos.toByteArray());

            preTmpFile.delete();
        }

    }

    /**
     * Alter pixels for images with a monochrome photometric interpretation.
     *
     * The specified color is mapped into a single value in the range allowed by the image's bits stored.
     *
     * The bufferedImage readers for monochrome images apply LUTs to the stored pixel values. In that case, we are
     * not working with the raw stored values and writing the edited pixels back out would require removing the LUTs.
     * Avoid this by grabbing the pixel data directly. For more sophisticated graphics operations, we will want to make
     * our own BufferedImage from this data.
     *
     * @param rect  Rectangular region to be modified.
     * @param color Color to fill the region.
     * @throws IOException
     */
    public void editMonochrome(Rectangle2D rect, Color color) throws IOException {

        int l = (int) rect.getMinX();
        int t = (int) rect.getMinY();
        int r = (int) rect.getWidth() + l;
        int b = (int) rect.getHeight() + t;

        int bitsStored = dataset.getInt(Tag.BitsStored, 8);
        int v = mapColorToGray( color, bitsStored);

        final int bitsAllocated = dataset.getInt(Tag.BitsAllocated, 8);
        final int rows = dataset.getInt(Tag.Rows, 0);
        final int cols = dataset.getInt(Tag.Columns, 0);
        final int nFames = dataset.getInt(Tag.NumberOfFrames, 1);

        byte[] bytes = dataset.getBytes(Tag.PixelData);
        VR vr = dataset.getVR(Tag.PixelData);
        boolean isBigEndian = dataset.bigEndian();

        // java bbuf is 4 bytes, big endian
        byte[] bbuf = ByteBuffer.allocate(Integer.BYTES).putInt(v).array();
        for (int iFrame = 0; iFrame < nFames; iFrame++) {
            int frameOffset = iFrame * rows * cols;
            for (int irow = t; irow < b; irow++) {
                for (int icol = l; icol < r; icol++) {
                    int i = 0;
                    switch (bitsAllocated) {
                        case 16:
                            i = 2 * (frameOffset + irow * cols + icol);
                            if (isBigEndian) {
                                bytes[i] = bbuf[Integer.BYTES - 1];
                                bytes[i + 1] = bbuf[Integer.BYTES - 2];
                            } else {
                                bytes[i + 1] = bbuf[Integer.BYTES - 1];
                                bytes[i] = bbuf[Integer.BYTES - 2];
                            }
                            break;
                        case 8:
                            i = frameOffset + irow * cols + icol;
                            bytes[i] = bbuf[Integer.BYTES - 1];
                            break;
                        default:
                            System.out.println("Unexpected bits allocated: " + bitsAllocated);
                            break;
                    }
                }
            }
        }

        dataset.setBytes(Tag.PixelData, vr, bytes);
    }

    /**
     * Map the color value into an integer gray value in the range allowed by bits stored.
     *
     * @param color Color to be mapped.
     * @param bitsStored Number of bits defining range of allowed gray scale values.
     * @return integer gray scale value.
     */
    public int mapColorToGray(Color color, int bitsStored) {
        int v;
        switch(bitsStored) {
        case 8:
            v = colorTo8bitGray(color);
            break;
        case 12:
            v = colorTo12bitGray(color);
            break;
        default:
            logger.warn("Unexpected bitsStored: " + bitsStored);
            v = colorTo8bitGray(color);
        }
        return v;
    }

    /**
     * Map the color to single gray value 0-255.
     *
     * @param c Color to be mapped
     * @return integer gray scale value expected to be 0-255.
     */
    protected int colorTo8bitGray( Color c) {
        int v8 = (int) Math.round( (c.getRed() + c.getGreen() + c.getBlue()) / 3.0);
        return v8;
    }

    /**
     * Map the color to a single gray-value 0-4095.
     *
     * The color is first mapped into 8 bits, then spread into 12 bits, so all 4096 values are not possible.
     *
     * @param c Color to be mapped.
     * @return integer gray scale value expected to be 0-4095.
     */
    protected int colorTo12bitGray( Color c) {
        int v8 = colorTo8bitGray( c);
        int v12 = (int) Math.round( 4095 * v8 / 255.0);
        return v12;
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
