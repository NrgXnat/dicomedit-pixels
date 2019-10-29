package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.UID;
import org.dcm4che3.io.DicomOutputStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.nrg.dicom.mizer.objects.DicomObjectFactory;
import org.nrg.dicom.mizer.objects.DicomObjectI;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

//@Disabled
public class DiskBufferedPixelEditHandlerTest {

    /**
     * This test writes modified images into /tmp/decompress. View the images there to manually check
     */
    @Test
    @Disabled
     public void transcode() {
        try {
            Map<String, String> testdata = new HashMap<>();
//            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//            testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
//            testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//            testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//            testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//            testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
            testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");

            ClassLoader loader = DiskBufferedPixelEditHandler.class.getClassLoader();
            for( String srcString: testdata.keySet()) {
                File src = new File(loader.getResource(srcString).toURI());
                File dst = new File(testdata.get(srcString));
                DicomObjectI dobj = DicomObjectFactory.newInstance( src);
                DiskBufferedPixelEditHandler dbpeh = new DiskBufferedPixelEditHandler();
                dbpeh.load( dobj);
                dbpeh.transcode();
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                try(DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), UID.ExplicitVRLittleEndian)) {
                    dos.writeDataset( dbpeh.getFmi(), dbpeh.getDataset());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

    /**
     * This test writes modified images into /tmp/decompress. View the images there to manually check
     */
    @Test
    @Disabled
    public void edit() {
        try {
            Map<String, String> testdata = new HashMap<>();
//            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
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
                DiskBufferedPixelEditHandler dbpeh = new DiskBufferedPixelEditHandler();
                dbpeh.load( dobj);
                dbpeh.transcode();
                Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);
                Color c = new Color(128, 128, 128);
                dbpeh.edit( rect, c);
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                try(DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), UID.ExplicitVRLittleEndian)) {
                    dos.writeDataset( dbpeh.getFmi(), dbpeh.getDataset());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    @Disabled
    public void process() {
        try {
            Map<String, String> testdata = new HashMap<>();
            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
            testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
            testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
            testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
            testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
            testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
            testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");

            ClassLoader loader = DiskBufferedSimplePixelEditHandler.class.getClassLoader();
            for( String srcString: testdata.keySet()) {
                File src = new File(loader.getResource(srcString).toURI());
                File dst = new File(testdata.get(srcString));
                DicomObjectI dobj = DicomObjectFactory.newInstance( src);
                Rectangle2D rect = new Rectangle2D.Float(50, 50, 100, 50);
                DiskBufferedSimplePixelEditHandler dbpeh = new DiskBufferedSimplePixelEditHandler();
                Color c = new Color(128, 128, 128);
                dbpeh.process(rect, c, dobj);
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                dobj.write( new FileOutputStream( dst));
            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    @Disabled
    public void comparePixels() {
        try {
            Map<String, String> testdata = new HashMap<>();
//            testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
            testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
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

                ImageValidator iv = new ImageValidator();
                iv.validate( src, dst, rect);

            }
        } catch (Exception e) {
            e.printStackTrace();
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    @Disabled
    public void colorTo12bitGray() {
        DiskBufferedSimplePixelEditHandler handler = new DiskBufferedSimplePixelEditHandler();

        for( int i = 0; i < 256; i++) {
            Color c = new Color(i,i,i);
            System.out.println("i: " + i + " v12: " + handler.colorTo12bitGray(c));
        }
    }
}