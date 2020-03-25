package org.nrg.dicom.pixeledit.impl;

import com.pixelmed.dicom.*;
import com.pixelmed.display.ImageEditUtilities;
import com.pixelmed.display.SourceImage;
import org.nrg.dicom.mizer.exceptions.MizerException;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.io.*;
import java.nio.file.Files;
import java.util.Vector;

/**
 * A Pixelmed-library-based PixelEditHandler that writes solid rectangular regions into images.
 *
 * Streams intermediate results to and from disk.
 * Uses pixelmed's ImageEditUtilities.blackout() which always uses zero as the fill color.
 * Logs warning if dicom object does not contain pixel data.
 *
 */
public class PixelmedPixelEditHandler extends SimpleRectanglePixelEditHandler {
    private static final Logger logger = LoggerFactory.getLogger( PixelmedPixelEditHandler.class);

    @Override
    public void process(Rectangle2D rect, Color color, DicomObjectI dobj) throws MizerException {
        try {
            AttributeList attributeList = loadAttributes( dobj);

            if( attributeList.isImage()) {
                SourceImage image = new SourceImage( attributeList);
                edit( image, attributeList, rect, color);
                update( attributeList, dobj);
            }
            else {
                logger.warn("Skipping non-image dicom.");
            }
        }
        catch( Exception e) {
            throw new MizerException("Error editing rectangular pixel region.", e);
        }
    }

    /**
     * Convert from DicomObjectI object to Pixelmed object.
     *
     * Has to stream to and from disk.
     *
     * @param dobj
     * @throws IOException
     * @throws MizerException
     */
    public AttributeList loadAttributes( DicomObjectI dobj) throws IOException, MizerException {
        AttributeList attributeList = new AttributeList();
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try (OutputStream os = new FileOutputStream(tmpFile)) {
            dobj.write(os);
        }

        DicomInputStream dis = null;
        try {
            dis = new DicomInputStream( new FileInputStream( tmpFile));
            attributeList.read( dis);

            return attributeList;
        } catch( DicomException e) {
            throw new MizerException( e);
        }
        finally {
            try {dis.close();} catch( IOException ignore) {}
            tmpFile.delete();
        }
    }

    public void edit( SourceImage image, AttributeList attributes, Rectangle2D rect, Color color) throws DicomException, IOException {
        Vector<Shape> shapes = new Vector<>();
        shapes.add( rect);
        ImageEditUtilities.blackout( image, attributes, shapes);
//        ImageEditUtilities.blackout( image, attributes, shapes, false, false, true, 0);
    }

    public void update( AttributeList attributes, DicomObjectI dobj) throws IOException, DicomException, MizerException {
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try {
            String tsuid = Attribute.getSingleStringValueOrEmptyString( attributes, TagFromName.TransferSyntaxUID);
            attributes.write( tmpFile, tsuid, true, true);
            dobj.deleteAllTags();
            dobj.read( tmpFile);
        }
        finally {
            tmpFile.delete();
        }
    }

    private int pickFillValue( SourceImage img, AttributeList attributes) {
        return (int) img.getMinimum();
    }

}
