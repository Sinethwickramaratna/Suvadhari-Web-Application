package com.suvadhari.familyapi.directory;

/** admin_api's directory could not be reached or answered with an error. */
public class DirectoryUnavailableException extends RuntimeException {

    public DirectoryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
