package io.dataforstartups.sdk;

/**
 * Thrown on HTTP 402. {@link #getErrorCode()} says why: {@code payment_required} when the plan does not include it,
 * {@code row_limit_reached} when the rows of the month are used up
 * or a file needs more than are left.
 */
public class PaymentRequiredException extends DataForStartupsException {
    private final String checkoutUrl;
    private final String resetsAt;

    public PaymentRequiredException(
            int statusCode,
            String errorCode,
            String apiMessage,
            String checkoutUrl,
            String resetsAt) {
        super(statusCode, errorCode, apiMessage);
        this.checkoutUrl = checkoutUrl;
        this.resetsAt = resetsAt;
    }

    /**
     * Where to upgrade, or null when a bigger plan would not help.
     */
    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    /**
     * When you get new rows, as an ISO 8601 date-time. Null unless the code is {@code row_limit_reached}.
     */
    public String getResetsAt() {
        return resetsAt;
    }
}
