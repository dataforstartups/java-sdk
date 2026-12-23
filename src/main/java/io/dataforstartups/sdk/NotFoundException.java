package io.dataforstartups.sdk;

/**
 * Thrown on HTTP 404 when a dataset or export is not found.
 */
public class NotFoundException extends DataForStartupsException {
    public NotFoundException(int statusCode, String errorCode, String apiMessage) {
        super(statusCode, errorCode, apiMessage);
    }
}
