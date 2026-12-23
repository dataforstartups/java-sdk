package io.dataforstartups.sdk;

/**
 * Thrown on HTTP 400 when request parameters or filters are invalid.
 */
public class InvalidRequestException extends DataForStartupsException {
    public InvalidRequestException(int statusCode, String errorCode, String apiMessage) {
        super(statusCode, errorCode, apiMessage);
    }
}
