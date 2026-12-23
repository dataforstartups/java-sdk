package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class ExportRequest {
    private final String format;
    private final Map<String, Object> filters;

    public ExportRequest(String format, Map<String, Object> filters) {
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException("format must not be null or blank");
        }
        this.format = format;
        this.filters = filters == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(filters));
    }

    public static ExportRequest csv() {
        return new ExportRequest("csv", null);
    }

    public static ExportRequest json() {
        return new ExportRequest("json", null);
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getFormat() {
        return format;
    }

    public Map<String, Object> getFilters() {
        return filters;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ExportRequest that)) {
            return false;
        }
        return Objects.equals(format, that.format)
                && Objects.equals(filters, that.filters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(format, filters);
    }

    @Override
    public String toString() {
        return "ExportRequest{"
                + "format='" + format + '\''
                + ", filters=" + filters
                + '}';
    }

    public static final class Builder {
        private String format;
        private Map<String, Object> filters;

        private Builder() {
        }

        public Builder format(String format) {
            this.format = format;
            return this;
        }

        public Builder filters(Map<String, Object> filters) {
            this.filters = filters == null ? null : new LinkedHashMap<>(filters);
            return this;
        }

        public Builder filter(String key, Object value) {
            if (this.filters == null) {
                this.filters = new LinkedHashMap<>();
            }
            this.filters.put(key, value);
            return this;
        }

        public ExportRequest build() {
            return new ExportRequest(format, filters);
        }
    }
}
