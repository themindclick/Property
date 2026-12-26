package com.propsell.domain.port;

/** PORT: where uploaded files (property photos) are kept. Local disk now, S3 or similar later. */
public interface FileStorage {

    /** Save the bytes and return the public URL (or path) the frontend should use. */
    String store(String originalFilename, String contentType, byte[] data);
}
