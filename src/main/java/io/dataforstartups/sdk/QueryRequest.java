package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class QueryRequest {
    private static final QueryRequest EMPTY = new QueryRequest(null, null, null, null);

    private final Map<String, Object> filters;
    private final String sort;
    private final Integer limit;
    private final String cursor;

    public QueryRequest(Map<String, Object> filters, String sort, Integer limit, String cursor) {
        this.filters = filters == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(filters));
        this.sort = sort;
        this.limit = limit;
        this.cursor = cursor;
    }

    public static QueryRequest empty() {
        return EMPTY;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<String, Object> getFilters() {
        return filters;
    }

    public String getSort() {
        return sort;
    }

    public Integer getLimit() {
        return limit;
    }

    public String getCursor() {
        return cursor;
    }

    public QueryRequest withCursor(String nextCursor) {
        return new QueryRequest(this.filters, this.sort, this.limit, nextCursor);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QueryRequest that)) {
            return false;
        }
        return Objects.equals(filters, that.filters)
                && Objects.equals(sort, that.sort)
                && Objects.equals(limit, that.limit)
                && Objects.equals(cursor, that.cursor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(filters, sort, limit, cursor);
    }

    @Override
    public String toString() {
        return "QueryRequest{"
                + "filters=" + filters
                + ", sort='" + sort + '\''
                + ", limit=" + limit
                + ", cursor='" + cursor + '\''
                + '}';
    }

    public static final class Builder {
        private Map<String, Object> filters;
        private String sort;
        private Integer limit;
        private String cursor;

        private Builder() {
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

        public Builder sort(String sort) {
            this.sort = sort;
            return this;
        }

        public Builder limit(Integer limit) {
            this.limit = limit;
            return this;
        }

        public Builder cursor(String cursor) {
            this.cursor = cursor;
            return this;
        }

        public QueryRequest build() {
            return new QueryRequest(filters, sort, limit, cursor);
        }
    }
}
