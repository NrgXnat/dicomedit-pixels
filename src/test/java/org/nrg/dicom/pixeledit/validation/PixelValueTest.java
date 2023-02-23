package org.nrg.dicom.pixeledit.validation;

@FunctionalInterface
public interface PixelValueTest {
    boolean testPixel( int x, int y, int z, PixelData sourcePixelData, PixelData generatedPixelData);
}
