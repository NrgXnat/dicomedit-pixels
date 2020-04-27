package org.nrg.dicom.pixeledit.debug;

import java.io.FileNotFoundException;
import java.io.PrintWriter;

public class FileLogger {
    private static PrintWriter pw;
    static {
        try {
            pw = new PrintWriter( "/tmp/pixelEditHandler.txt");
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }

    static public void log(String s) {
        pw.println(s);
        pw.flush();
    }
}
