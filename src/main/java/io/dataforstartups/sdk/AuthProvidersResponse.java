package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class AuthProvidersResponse {
    private final boolean emailOtp;
    private final boolean google;
    private final boolean github;

    @JsonCreator
    public AuthProvidersResponse(
            @JsonProperty("email_otp") boolean emailOtp,
            @JsonProperty("google") boolean google,
            @JsonProperty("github") boolean github) {
        this.emailOtp = emailOtp;
        this.google = google;
        this.github = github;
    }

    @JsonProperty("email_otp")
    public boolean isEmailOtp() {
        return emailOtp;
    }

    public boolean isGoogle() {
        return google;
    }

    public boolean isGithub() {
        return github;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AuthProvidersResponse that)) {
            return false;
        }
        return emailOtp == that.emailOtp
                && google == that.google
                && github == that.github;
    }

    @Override
    public int hashCode() {
        return Objects.hash(emailOtp, google, github);
    }

    @Override
    public String toString() {
        return "AuthProvidersResponse{"
                + "emailOtp=" + emailOtp
                + ", google=" + google
                + ", github=" + github
                + '}';
    }
}
