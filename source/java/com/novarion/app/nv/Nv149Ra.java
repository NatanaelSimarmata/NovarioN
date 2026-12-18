package com.novarion.app.nv;

import java.io.IOException;


public interface Nv149Ra {

    long length() throws IOException;


    int read(long pos, byte[] b, int off, int len) throws IOException;


    String name();

    void close();
}
