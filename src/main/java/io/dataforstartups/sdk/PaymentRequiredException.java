package io.dataforstartups.sdk;

/**
 * Thrown on HTTP 402 when a paid plan is required (includes optional checkout URL).
 */
public class PaymentRequiredException extends DataForStartupsException {
    private final String checkoutUrl;

    public PaymentRequiredException(int statusCode, String errorCode, String apiMessage, String checkoutUrl) {
        super(statusCode, errorCode, apiMessage);
        this.checkoutUrl = checkoutUrl;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }
}
