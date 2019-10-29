package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.io.DicomInputStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

import static org.junit.jupiter.api.Assertions.fail;

//@Disabled
public class MultiFramePixelEditHandlerTest {

    @Test
    @Disabled
    public void process() {

        try {
            System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
            MultiFramePixelEditHandler handler = new MultiFramePixelEditHandler();
            ClassLoader loader = SimplePixelEditHandler.class.getClassLoader();

            ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
//            DicomInputStream dicomStream = new DicomInputStream( loader.getResourceAsStream("multi-frame/xa-jpeg1.dcm"));
            DicomInputStream dicomStream = new DicomInputStream( loader.getResourceAsStream("nw-11akaqb.dcm"));
            reader.setInput(dicomStream);

            String shapeProperties = "l=100,t=100,r=200,b=200";
            String algorithmProperties = "v=100";
            handler.writeEVLE( reader);
//            handler.process("rectangle", shapeProperties, "solid", algorithmProperties, reader);

//            try (FileOutputStream os = new FileOutputStream(new File("/tmp/test.dcm"))) {
//                dicomObject.write(os);
//            }
        } catch( Exception e) {
            fail( "Unexpected exception: " + e);
        }
    }
}