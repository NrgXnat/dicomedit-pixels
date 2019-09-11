package org.nrg.dicom.pixeledit.impl;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class ProcessorTest {

    @Test
    void transcode() {
        try {
            MultiFramePixelEditHandler handler = new MultiFramePixelEditHandler();
            handler.transcode( new File("/tmp/nw.dcm"), new File("/tmp/nw-trans.dcm"));
        }
        catch( Exception e) {
            fail("Unexpected exception: " + e);
        }
    }
}