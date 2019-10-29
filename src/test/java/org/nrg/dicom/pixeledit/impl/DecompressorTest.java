package org.nrg.dicom.pixeledit.impl;

import jdk.nashorn.internal.ir.annotations.Ignore;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.data.UID;
import org.dcm4che3.imageio.codec.TransferSyntaxType;
import org.dcm4che3.io.DicomInputStream;
import org.dcm4che3.io.DicomOutputStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

//@Disabled
public class DecompressorTest {

    @Test
    @Disabled
    public void transcodeFiles() {
        Decompressor decompressor = new Decompressor();

        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                decompressor.transcode(src, dst);
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    public void transcodeAttributes() {
        Decompressor decompressor = new Decompressor();

        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
//        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                DicomInputStream dis = new DicomInputStream( src);

                decompressor.transcodetmpfile( dis.readFileMetaInformation(), dis.readDataset(-1,-1));
                Attributes fmi = decompressor.getFmi();
                Attributes dataset = decompressor.getDataset();

                DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), fmi.getString(Tag.TransferSyntaxUID));
                dos.writeDataset( fmi, dataset);
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    @Disabled
    public void editTest() {
        Decompressor decompressor = new Decompressor();

        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
//        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                DicomInputStream dis = new DicomInputStream( src);

                decompressor.transcodetmpfile( dis.readFileMetaInformation(), dis.readDataset(-1,-1));
                Attributes fmi = decompressor.getFmi();
                Attributes dataset = decompressor.getDataset();

                decompressor.edit( fmi, dataset);
                fmi = decompressor.getFmi();
                dataset = decompressor.getDataset();

                DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), fmi.getString(Tag.TransferSyntaxUID));
                dos.writeDataset( fmi, dataset);
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    public void rewriteTest() {

        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                DicomInputStream dis = new DicomInputStream( src);

                Attributes fmi = dis.readFileMetaInformation();
                Attributes dataset = dis.readDataset(-1, -1);
                String src_tsuid = fmi.getString(Tag.TransferSyntaxUID);
                String dst_tsuid = ( TransferSyntaxType.forUID( src_tsuid).isPixeldataEncapsulated())? src_tsuid: UID.ExplicitVRLittleEndian;
                DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), dst_tsuid);
                dos.writeDataset( dataset.createFileMetaInformation(dst_tsuid), dataset);
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    public void streamTest() {
        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                DicomInputStream dis = new DicomInputStream( src);
                Attributes dataset =  dis.readDataset(-1,-1);
                Attributes fmi = dis.readFileMetaInformation();
//                DicomOutputStream dos = new DicomOutputStream( new FileO  utputStream( dst), UID.ExplicitVRLittleEndian);
//                dos.writeDataset( dataset.createFileMetaInformation(UID.ExplicitVRLittleEndian), dataset);

                PipedOutputStream pos = new PipedOutputStream();
                String tsuid = fmi.getString( Tag.TransferSyntaxUID);
                DicomOutputStream dosp = new DicomOutputStream( pos, tsuid);

                PipedInputStream pis = new PipedInputStream( pos);
                new Thread(
                        new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    dosp.writeDataset( fmi, dataset);
                                    dosp.flush();
//                                    dataset.writeTo( dosp);
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                                finally {
                                    if( pos != null) try { pos.close();} catch( IOException ignore) {}
                                    if( dosp != null) try { dosp.close();} catch( IOException ignore) {}
                                }
                            }
                        }
                ).start();

                DicomInputStream disp = new DicomInputStream( pis);
//                Attributes newFmi = disp.readFileMetaInformation();
                Attributes newDataset = disp.readDataset( -1,-1);

                System.out.println( dataset.getString( Tag.PatientID));
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    public void streamWriteTest() {
        Map<String, String> testdata = new HashMap<>();
//        testdata.put("nw-11akaqb.dcm", "/tmp/decompressed/nw-11akaqb.dcm");
//        testdata.put("single-frame/CT-ivle-mono2-12bits.dcm", "/tmp/decompressed/single-frame/CT-ivle-mono2-12bits.dcm");
//        testdata.put("single-frame/US-evbe-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evbe-rgb-8bits.dcm");
        testdata.put("single-frame/US-evle-mono2-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-mono2-8bits.dcm");
//        testdata.put("single-frame/US-evle-rgb-8bits.dcm", "/tmp/decompressed/single-frame/US-evle-rgb-8bits.dcm");
//        testdata.put("multi-frame/us-rle-8bit.dcm", "/tmp/decompressed/multi-frame/us-rle-8bit.dcm");
//        testdata.put("multi-frame/US-rle-pal-8bits.dcm", "/tmp/decompressed/multi-frame/US-rle-pal-8bits.dcm");
//        testdata.put("multi-frame/xa-jpeg1.dcm", "/tmp/decompressed/multi-frame/xa-jpeg1.dcm");
        ClassLoader loader = Decompressor.class.getClassLoader();

        try {
            for( String srcString: testdata.keySet()) {
                File src  = new File( loader.getResource(srcString).toURI());
                File dst = new File( testdata.get( srcString));
                if( ! dst.getParentFile().exists()) Files.createDirectories( dst.getParentFile().toPath());
                DicomInputStream dis = new DicomInputStream( src);
                Attributes dataset =  dis.readDataset(-1,-1);
                Attributes fmi = dis.readFileMetaInformation();
//                DicomOutputStream dos = new DicomOutputStream( new FileOutputStream( dst), UID.ExplicitVRLittleEndian);
//                dos.writeDataset( dataset.createFileMetaInformation(UID.ExplicitVRLittleEndian), dataset);

                PipedOutputStream pos = new PipedOutputStream();
                String tsuid = fmi.getString( Tag.TransferSyntaxUID);
                DicomOutputStream dosp = new DicomOutputStream( pos, tsuid);

                PipedInputStream pis = new PipedInputStream( pos);
                new Thread(
                        new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    dosp.writeDataset( fmi, dataset);
                                    dosp.flush();
//                                    dataset.writeTo( dosp);
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                                finally {
                                    if( pos != null) try { pos.close();} catch( IOException ignore) {}
                                    if( dosp != null) try { dosp.close();} catch( IOException ignore) {}
                                }
                            }
                        }
                ).start();

                DicomInputStream disp = new DicomInputStream( pis);
//                Attributes newFmi = disp.readFileMetaInformation();
                Attributes newDataset = disp.readDataset( -1,-1);

                System.out.println( dataset.getString( Tag.PatientID));
            }
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

}