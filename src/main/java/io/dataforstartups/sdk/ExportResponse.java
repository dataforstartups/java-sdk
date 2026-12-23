package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class ExportResponse {
    private final String url;
    private final String expiresAt;

    @JsonCreator
    public ExportResponse(
            @JsonProperty("url") String url,
            @JsonProperty("expires_at") String expiresAt) {
        this.url = url;
        this.expiresAt = expiresAt;
    }

    public String getUrl() {
        return url;
    }

    @JsonProperty("expires_at")
    public String getExpiresAt() {
        return expiresAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ExportResponse that)) {
            return false;
        }
        return Objects.equals(url, that.url)
                && Objects.equals(expiresAt, that.expiresAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, expiresAt);
    }

    @Override
    public String toString() {
        return "ExportResponse{"
                + "url='" + url + '\''
                + ", expiresAt='" + expiresAt + '\''
                + '}';
    }
}
