package org.nrg.dicom.pixeledit.impl;

import org.junit.jupiter.api.Test;
import org.nrg.dicom.mizer.objects.DicomObjectFactory;
import org.nrg.dicom.mizer.objects.DicomObjectI;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class SimplePixelEditorTest {

    @Test
    public void addShape() {

        try {
            SimplePixelEditHandler handler = new SimplePixelEditHandler();
            ClassLoader loader = SimplePixelEditHandler.class.getClassLoader();
            DicomObjectI dicomObject = DicomObjectFactory.newInstance( loader.getResourceAsStream("single-frame/US-evbe-rgb-8bits.dcm"));
            String shapeProperties = "l=100,t=100,r=200,b=200";
            String algorithmProperties = "v=100";
            handler.apply("rectangle", shapeProperties, "solid", algorithmProperties, dicomObject);

            try (FileOutputStream os = new FileOutputStream(new File("/tmp/test.dcm"))) {
                dicomObject.write(os);
            }
        } catch( Exception e) {
            fail( "Unexpected exception: " + e);
        }
    }

    @Test
    public void ctract() {
        try {
            SimplePixelEditHandler pixelEditor = new SimplePixelEditHandler();
            ClassLoader loader = SimplePixelEditHandler.class.getClassLoader();
            DicomObjectI dicomObject = DicomObjectFactory.newInstance( loader.getResourceAsStream("single-frame/US-evle-mono2-8bits.dcm"));
            String shapeProperties = "l=315,t=1,r=1177,b=66";
            String algorithmProperties = "v=34";
            pixelEditor.apply("rectangle", shapeProperties, "solid", algorithmProperties, dicomObject);

            try (FileOutputStream os = new FileOutputStream(new File("/tmp/test.dcm"))) {
                dicomObject.write(os);
            }
        } catch( Exception e) {
            fail( "Unexpected exception: " + e);
        }
    }

    @Test
    public void mono2_12bit() {
        try {
            SimplePixelEditHandler pixelEditor = new SimplePixelEditHandler();
            ClassLoader loader = SimplePixelEditHandler.class.getClassLoader();
            DicomObjectI dicomObject = DicomObjectFactory.newInstance( loader.getResourceAsStream("single-frame/CT-ivle-mono2-12bits.dcm"));
            String shapeProperties = "l=100,t=100,r=200,b=200";
            String algorithmProperties = "v=100";
            pixelEditor.apply( "rectangle", shapeProperties, "solid", algorithmProperties, dicomObject);

            try (FileOutputStream os = new FileOutputStream(new File("/tmp/test.dcm"))) {
                dicomObject.write(os);
            }
        } catch( Exception e) {
            fail( "Unexpected exception: " + e);
        }
    }
}