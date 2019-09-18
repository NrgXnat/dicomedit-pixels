package org.nrg.dicom.pixeledit.impl;

import org.junit.jupiter.api.Test;
import org.nrg.dicom.mizer.objects.DicomObjectFactory;
import org.nrg.dicom.mizer.objects.DicomObjectI;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.net.URISyntaxException;

import static org.junit.jupiter.api.Assertions.*;

class DiskBufferedPixelEditHandlerTest {

    @Test
    void process() {
        try {
            ClassLoader loader = DiskBufferedPixelEditHandler.class.getClassLoader();
            File file = new File( loader.getResource("single-frame/US-evle-mono2-8bits.dcm").toURI());
            DicomObjectI dobj = DicomObjectFactory.newInstance( file);
            Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);
            DiskBufferedPixelEditHandler dbpeh = new DiskBufferedPixelEditHandler();
            Color c = new Color(128,128,128);
            dbpeh.process( rect, c, dobj);
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }
}