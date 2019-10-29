package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.io.DicomInputStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

import static org.junit.jupiter.api.Assertions.fail;

//@Disabled
public class BufferedImagePixelEditHandlerTest {

    @Test
    @Disabled
   public void process() {

        try {
            System.load("/Users/drm/Library/Java/Extensions/libopencv_java.dylib");
            BufferedImagePixelEditHandler handler = new BufferedImagePixelEditHandler();
            ClassLoader loader = SimplePixelEditHandler.class.getClassLoader();

            ImageReader reader = ImageIO.getImageReadersByFormatName("DICOM").next();
//            DicomInputStream dicomStream = new DicomInputStream( loader.getResourceAsStream("single-frame/US-evle-mono2-8bits.dcm"));
            DicomInputStream dicomStream = new DicomInputStream( loader.getResourceAsStream("j2k-images/J2KI/CT1_J2KI"));
            reader.setInput(dicomStream);

            String shapeProperties = "l=100,t=100,r=200,b=200";
            String algorithmProperties = "v=100";
            handler.process("rectangle", shapeProperties, "solid", algorithmProperties, reader);

//            try (FileOutputStream os = new FileOutputStream(new File("/tmp/test.dcm"))) {
//                dicomObject.write(os);
//            }
        } catch( Exception e) {
            fail( "Unexpected exception: " + e);
        }
    }
}