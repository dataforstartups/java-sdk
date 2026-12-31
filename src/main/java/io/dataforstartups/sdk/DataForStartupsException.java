package io.dataforstartups.sdk;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Base runtime exception for all DataForStartups API and client errors.
 * Never includes credentials or Authorization headers.
 */
public class DataForStartupsException extends RuntimeException {
    private final int statusCode;
    private final String errorCode;
    private final String apiMessage;
    private List<Map<String, Object>> partialRows = List.of();
    private String resumeCursor;

    public DataForStartupsException(String message) {
        this(0, null, message, null);
    }

    public DataForStartupsException(String message, Throwable cause) {
        this(0, null, message, cause);
    }

    public DataForStartupsException(int statusCode, String errorCode, String apiMessage) {
        this(statusCode, errorCode, apiMessage, null);
    }

    public DataForStartupsException(int statusCode, String errorCode, String apiMessage, Throwable cause) {
        super(formatMessage(statusCode, errorCode, apiMessage), cause);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
        this.apiMessage = apiMessage;
    }

    private static String formatMessage(int statusCode, String errorCode, String apiMessage) {
        StringBuilder sb = new StringBuilder();
        if (statusCode > 0) {
            sb.append("HTTP ").append(statusCode);
        }
        if (errorCode != null && !errorCode.isBlank()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append('[').append(errorCode).append(']');
        }
        if (apiMessage != null && !apiMessage.isBlank()) {
            if (sb.length() > 0) {
                sb.append(": ");
            }
            sb.append(apiMessage);
        }
        return sb.length() > 0 ? sb.toString() : "DataForStartups API error";
    }

    public int getStatusCode() {
        return statusCode;
    }

    /**
     * The code the API sent, such as {@code row_limit_reached}. New codes can be added at any time.
     */
    public String getErrorCode() {
        return errorCode;
    }

    public String getApiMessage() {
        return apiMessage;
    }

    /**
     * The rows {@code queryAll} got before this error. They already count towards your month. Empty for other calls.
     */
    public List<Map<String, Object>> getPartialRows() {
        return partialRows;
    }

    /**
     * The cursor of the page that failed in {@code queryAll}. Null when that was the first page, and for other calls.
     */
    public String getResumeCursor() {
        return resumeCursor;
    }

    void keepPartialRows(List<Map<String, Object>> rows, String cursor) {
        this.partialRows = Collections.unmodifiableList(rows);
        this.resumeCursor = cursor;
    }
}
