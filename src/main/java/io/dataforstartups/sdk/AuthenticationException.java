package io.dataforstartups.sdk;

/**
 * Thrown on HTTP 401 (unauthorized) or 403 (insufficient_scope).
 */
public class AuthenticationException extends DataForStartupsException {
    public AuthenticationException(int statusCode, String errorCode, String apiMessage) {
        super(statusCode, errorCode, apiMessage);
    }
}
