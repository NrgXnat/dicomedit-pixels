package org.nrg.dicom.pixeledit.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.nrg.dicom.dicomedit.pixels.PixelEditHandler;
import org.nrg.dicom.mizer.exceptions.MizerException;
import org.nrg.dicom.mizer.objects.DicomObjectI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public abstract class JsonPixelEditHandler implements PixelEditHandler {
    private static final List<String> knownShapes = Arrays.asList( "RECTANGLE");
    private static final List<String> knownFills = Arrays.asList( "SOLID");
    private static final Logger logger = LoggerFactory.getLogger(JsonPixelEditHandler.class);

    @Override
    public boolean handles( String shape, String shapeProperties, String algorithm, String algorithmProperties, DicomObjectI dicomObject) {
        boolean handles;

        try {
            HandlerProperties properties = new HandlerProperties( shape);
            handles =  knownRegions( properties);
        } catch (Exception e) {
            e.printStackTrace();
            handles = false;
        }
        return handles;
    }

    public boolean knownRegions( HandlerProperties properties) {
        return properties.getRegions().stream().allMatch(Region::isKnown);
    }

    public static class Param {
        String algorithm;
        List<Region> regions;

        public List<Region> getRegions() {
            return regions;
        }

        public void setRegions(List<Region> regions) {
            this.regions = regions;
        }

        public String getAlgorithm() {
            return algorithm;
        }

        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }
    }

    public static class Region {
        NamedProperties shape;
        NamedProperties fill;

        public NamedProperties getShape() {
            return shape;
        }

        public void setShape(NamedProperties shape) {
            this.shape = shape;
        }

        public NamedProperties getFill() {
            return fill;
        }

        public void setFill(NamedProperties fill) {
            this.fill = fill;
        }

        public boolean isKnown() {
            if( shape != null && shape.name != null && fill != null && fill.name != null) {
                return knownShapes.stream().anyMatch( ks-> ks.equals( shape.name.trim().toUpperCase()))
                        && knownFills.stream().anyMatch( kf -> kf.equals( fill.name.trim().toUpperCase()));
            }
            return false;
        }
    }

    public static class NamedProperties {
        String name;
        Map<String,String> properties;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Map<String, String> getProperties() {
            return properties;
        }

        public void setProperties(Map<String, String> properties) {
            this.properties = properties;
        }

        public String getProperty( String key) {
            return properties.get(key);
        }

        public String getAlternativeProperty( List<String> keys) {
            String property;
            for( String key: keys) {
                if( properties.containsKey(key))
                    return properties.get(key);
            }
            return null;
        }
    }

    @Override
    public void apply( String shape, String shapePropertiesString, String algorithm,
                     String algorithmPropertiesString, DicomObjectI dicomObject) throws Exception {

        HandlerProperties properties = new HandlerProperties( shape);

        process( properties, dicomObject);
    }

    public abstract void process( HandlerProperties properties, DicomObjectI dicomObjectI) throws MizerException;

    public class HandlerProperties {
        private Param param;

        public HandlerProperties( String s) throws Exception {
            ObjectMapper mapper = new ObjectMapper();
            param = mapper.readValue( s, Param.class);
        }

        public int getNumberOfRegions() {
            return param.regions.size();
        }
        public List<Region> getRegions() {
            return param.getRegions();
        }
        public int getLeft( int regionIndex) {
            Region r = param.getRegions().get(regionIndex);
            String s = r.getShape().getAlternativeProperty( Arrays.asList( "left", "l"));
            try {
                int l = Integer.parseInt( s);
                return l;
            }
            catch( NumberFormatException e) {
                throw new IllegalArgumentException("Region has non-integer 'left' parameter: " + s);
            }
        }
        public int getRight( int regionIndex) {
            Region r = param.getRegions().get(regionIndex);
            String s = r.getShape().getAlternativeProperty( Arrays.asList( "right", "r"));
            try {
                int l = Integer.parseInt( s);
                return l;
            }
            catch( NumberFormatException e) {
                throw new IllegalArgumentException("Region has non-integer 'right' parameter: " + s);
            }
        }
        public int getTop( int regionIndex) {
            Region r = param.getRegions().get(regionIndex);
            String s = r.getShape().getAlternativeProperty( Arrays.asList( "top", "t"));
            try {
                int l = Integer.parseInt( s);
                return l;
            }
            catch( NumberFormatException e) {
                throw new IllegalArgumentException("Region has non-integer 'top' parameter: " + s);
            }
        }
        public int getBottom( int regionIndex) {
            Region r = param.getRegions().get(regionIndex);
            String s = r.getShape().getAlternativeProperty( Arrays.asList( "bottom", "b"));
            try {
                int l = Integer.parseInt( s);
                return l;
            }
            catch( NumberFormatException e) {
                throw new IllegalArgumentException("Region has non-integer 'bottom' parameter: " + s);
            }
        }
        public Color getColor( int regionIndex) {
            Region reg = param.getRegions().get(regionIndex);
            String s = reg.getFill().getAlternativeProperty( Arrays.asList( "value", "v"));
            if( s != null) {
                try {
                    int v = Integer.parseInt(s);
                    return new Color(v, v, v);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Region has non-integer color 'value' parameter: " + s);
                }
            }
            else {
                String rs = reg.getFill().getAlternativeProperty( Arrays.asList( "red", "r"));
                String gs = reg.getFill().getAlternativeProperty( Arrays.asList( "green", "g"));
                String bs = reg.getFill().getAlternativeProperty( Arrays.asList( "blue", "b"));
                try {
                    int r = Integer.parseInt(rs);
                    int g = Integer.parseInt(gs);
                    int b = Integer.parseInt(bs);
                    return new Color(r,g,b);
                }
                catch( NumberFormatException e) {
                    throw new IllegalArgumentException("Region has non-integer red, green or blue parameter: " + rs + "," + gs + "," + bs);
                }
            }
        }

        public Rectangle2D getRectangle( int regionIndex) {
            int w = getRight(regionIndex) - getLeft(regionIndex) + 1;
            int h = getBottom(regionIndex) - getTop(regionIndex) + 1;
            return new Rectangle2D.Float( getLeft(regionIndex), getTop(regionIndex), w, h);
        }
    }

}
