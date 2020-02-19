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
 * A Pixelmed-library-based PixelEditHandler that writes solid rectangular regions into images. It streams intermediate
 * results to and from disk.
 *
 */
public class PixelmedPixelEditHandler extends SimpleRectanglePixelEditHandler {
    private static final Logger logger = LoggerFactory.getLogger( PixelmedPixelEditHandler.class);

    private DicomObjectI _dobj;
    private SourceImage _image;
    private AttributeList _attributes = new AttributeList();

    private MyLogger _myLogger = null;

    @Override
    public void process(Rectangle2D rect, Color color, DicomObjectI dobj) throws MizerException {
        try {
//            throw new MizerException("Die. Die. Die.");
//                _myLogger = myLogger;
//                _myLogger.log("Process");
                load(dobj);

                edit(rect, color);

                update();
//                _myLogger.close();
//            }
        }
        catch( Exception e) {
            throw new MizerException("Error editing rectangular pixel region.", e);
        }
    }

    /**
     * Convert from DicomObjectI object to Pixelmed object.
     *
     * @param dobj
     * @throws IOException
     * @throws MizerException
     */
    public void load( DicomObjectI dobj) throws IOException, MizerException {
        _dobj = dobj;
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try (OutputStream os = new FileOutputStream(tmpFile)) {
            dobj.write(os);
        }

        DicomInputStream dis = null;
        try {
            dis = new DicomInputStream( new FileInputStream( tmpFile));
            _attributes.read( dis);
            _image = new SourceImage( _attributes);
        } catch( DicomException e) {
            throw new MizerException( e);
        }
        finally {
            try {dis.close();} catch( IOException ignore) {}
            tmpFile.delete();
        }
    }

    public void edit( Rectangle2D rect, Color color) throws DicomException, IOException {
        Vector<Shape> shapes = new Vector<>();
        shapes.add( rect);
//        _myLogger.log("image: " + _image );
//        _myLogger.log("attributes: " + _attributes);
        ImageEditUtilities.blackout( _image, _attributes, shapes);
    }

    public void update() throws IOException, DicomException, MizerException {
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try {
            String tsuid = Attribute.getSingleStringValueOrEmptyString( _attributes, TagFromName.TransferSyntaxUID);
            _attributes.write( tmpFile, tsuid, true, true);
            _dobj.deleteAllTags();
            _dobj.read( tmpFile);
        }
        finally {
            tmpFile.delete();
        }
    }

    public void update1() throws IOException, DicomException, MizerException {
        DicomOutputStream dos = null;
        File tmpFile = Files.createTempFile("pe.", ".dcm").toFile();
        try {
            dos = new DicomOutputStream(new FileOutputStream(tmpFile), null, TransferSyntax.ExplicitVRLittleEndian);
            _attributes.write(dos, true);
            _dobj.deleteAllTags();
            _dobj.read( tmpFile);
        }
        finally {
            try {dos.close();} catch( IOException ignore) {}
            tmpFile.delete();
        }
    }

}
