package org.nrg.dicom.pixeledit.impl;

import org.junit.jupiter.api.Test;
import org.nrg.dicom.mizer.objects.DicomObjectFactory;
import org.nrg.dicom.mizer.objects.DicomObjectI;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonRectanglePixelEditHandlerTest {

    @Test
    void process() {
        try {
            Map<String, String> testdata = new HashMap<>();
            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//            testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
//            testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//            testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//            testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//            testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//            testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");

            ClassLoader loader = DiskBufferedSimplePixelEditHandler.class.getClassLoader();
            for( String srcString: testdata.keySet()) {
                File src = new File(loader.getResource(srcString).toURI());
                File dst = new File(testdata.get(srcString));
                File jsonFile = new File( loader.getResource( "oneRectRegion.json").toURI());
                String jsonString = new String( Files.readAllBytes( jsonFile.toPath()));
                DicomObjectI dobj = DicomObjectFactory.newInstance( src);

                JsonRectanglePixelEditHandler eh = new JsonRectanglePixelEditHandler();
                eh.apply( jsonString, null, null, null, dobj);
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                dobj.write( new FileOutputStream( dst));
            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    void comparePixels() {
        try {
            Map<String, String> testdata = new HashMap<>();
            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//            testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
//            testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//            testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//            testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//            testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//            testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");

            ClassLoader loader = DiskBufferedPixelEditHandler.class.getClassLoader();
            for( String srcString: testdata.keySet()) {
                File src = new File(loader.getResource(srcString).toURI());
                File dst = new File(testdata.get(srcString));
                DicomObjectI dobj = DicomObjectFactory.newInstance( src);
                Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);

                ImageValidator iv = new ImageValidator( src, dst);
                iv.validate( src, dst);

            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

}