package org.nrg.dicom.pixeledit.impl;

import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.data.VR;
import org.nrg.dicom.dicomedit.pixels.PixelEditHandler;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;


public class SimplePixelEditHandler implements PixelEditHandler {
    private static final Logger logger = LoggerFactory.getLogger(SimplePixelEditHandler.class);

    @Override
    public boolean handles( String shape, String shapeProperties, String algorithm, String algorithmProperties, DicomObjectI dicomObject) {
        boolean knownShape = "RECTANGLE".equals( shape != null? shape.trim().toUpperCase(): "");
        boolean knownAlogorithm = "SOLID".equals( algorithm != null? algorithm.trim().toUpperCase(): "");
        return knownShape && knownAlogorithm;
    }

    @Override
    public void apply( String shape, String shapePropertiesString, String algorithm,
                     String algorithmPropertiesString, DicomObjectI dicomObject) throws Exception {

        String ts_uid = dicomObject.getString( Tag.TransferSyntaxUID);
        String ts = UID.nameOf( ts_uid);
        int rows = Integer.parseInt( dicomObject.getString( Tag.Rows));
        int cols = Integer.parseInt( dicomObject.getString( Tag.Columns));
        int samplesPerPixel = Integer.parseInt( dicomObject.getString( Tag.SamplesPerPixel));
        int bitsAllocated = Integer.parseInt( dicomObject.getString( Tag.BitsAllocated));
        int bitsStored = Integer.parseInt( dicomObject.getString( Tag.BitsStored));
        int hightBit = Integer.parseInt( dicomObject.getString( Tag.HighBit));

        Map<String, Object> shapePropertyMap = parseRectangleShapeProperties( shapePropertiesString);
        Map<String, Object> algorithmPropertyMap = parseFillAlgorithmProperties( algorithmPropertiesString);

        int l = (int) shapePropertyMap.get("left");
        int t = (int) shapePropertyMap.get("top");
        int r = (int) shapePropertyMap.get("right");
        int b = (int) shapePropertyMap.get("bottom");
        int v = (int) algorithmPropertyMap.get("value");

        byte[] bytes = dicomObject.getBytes( Tag.PixelData);
        VR vr = VR.valueOf( dicomObject.getVR( Tag.PixelData));
        boolean isBigEndian = isBigEndian( ts_uid);

        // java bbuf is 4 bytes, big endian
        byte[] bbuf = ByteBuffer.allocate(Integer.BYTES).putInt( v).array();
        for (int irow = t; irow < b; irow++) {
            for (int icol = l; icol < r; icol++) {
                int i = 0;
                switch (bitsAllocated) {
                    case 16:
                        i = 2 * (irow * cols + icol);
                        if( isBigEndian) {
                            bytes[i + 1] = bbuf[Integer.BYTES - 1];
                            bytes[i] = bbuf[Integer.BYTES - 2];
                        }
                        else {
                            bytes[i] = bbuf[Integer.BYTES - 1];
                            bytes[i+1] = bbuf[Integer.BYTES - 2];
                        }
                        break;
                    case 8:
                        i = irow * cols + icol;
                        bytes[i] = bbuf[Integer.BYTES - 1];
                        break;
                    default:
                        System.out.println("Unexpected bits allocated: " + bitsAllocated);
                        break;
                }
            }
        }

        dicomObject.putBytes( Tag.PixelData, vr.toString(), bytes);
    }

    private boolean isBigEndian( String ts_uid) {
        return (UID.ExplicitVRBigEndianRetired.equals( ts_uid));
    }

    private Properties parseProperties( String s) throws IOException {
        Properties properties = new Properties();
        if( s != null) {
            String propertyString = s.replaceAll("\\s+", "").replaceAll(",", "\n");
            try( InputStream is = new ByteArrayInputStream( propertyString.getBytes())) {
                properties.load( is);
            }
        }
        return properties;
    }

    private final String[] shapePropertyNames = {"left", "right", "top", "bottom"};

    private Map<String, Object> parseRectangleShapeProperties(String s) throws Exception {
        Properties properties = parseProperties(s);
        Map<String, Object> propertyMap = new HashMap<>();

        for (String name : shapePropertyNames) {
            switch (name) {
                case "left":
                    String v = properties.getProperty("left");
                    if( v == null) v = properties.getProperty("l");
                    if( v == null) throw new IllegalArgumentException("Missing rectangle shape parameter 'left'");
                    propertyMap.put( name, Integer.parseInt(v));
                    break;
                case "right":
                    v = properties.getProperty("right");
                    if( v == null) v = properties.getProperty("r");
                    if( v == null) throw new IllegalArgumentException("Missing rectangle shape parameter 'right'");
                    propertyMap.put( name, Integer.parseInt(v));
                    break;
                case "top":
                    v = properties.getProperty("top");
                    if( v == null) v = properties.getProperty("t");
                    if( v == null) throw new IllegalArgumentException("Missing rectangle shape parameter 'top'");
                    propertyMap.put( name, Integer.parseInt(v));
                    break;
                case "bottom":
                    v = properties.getProperty("bottom");
                    if( v == null) v = properties.getProperty("b");
                    if( v == null) throw new IllegalArgumentException("Missing rectangle shape parameter 'bottom'");
                    propertyMap.put( name, Integer.parseInt(v));
                    break;
            }
        }
        return propertyMap;
    }

    private final String[] algorithmPropertyNames = {"value"};

    private Map<String, Object> parseFillAlgorithmProperties(String s) throws Exception {
        Properties properties = parseProperties(s);
        Map<String, Object> propertyMap = new HashMap<>();

        for (String name : algorithmPropertyNames) {
            switch (name) {
                case "value":
                    String v = properties.getProperty("value");
                    if( v == null) v = properties.getProperty("v");
                    if( v == null) throw new IllegalArgumentException("Missing fill algorithm parameter 'value'");
                    propertyMap.put( name, Integer.parseInt(v));
                    break;
            }
        }
        return propertyMap;
    }

}
