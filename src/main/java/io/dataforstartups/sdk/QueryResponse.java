package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class QueryResponse {
    private final List<Map<String, Object>> rows;
    private final String nextCursor;
    private final boolean previewLimited;

    @JsonCreator
    public QueryResponse(
            @JsonProperty("rows") List<Map<String, Object>> rows,
            @JsonProperty("next_cursor") String nextCursor,
            @JsonProperty("preview_limited") boolean previewLimited) {
        this.rows = rows == null ? Collections.emptyList() : Collections.unmodifiableList(rows);
        this.nextCursor = nextCursor;
        this.previewLimited = previewLimited;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    @JsonProperty("next_cursor")
    public String getNextCursor() {
        return nextCursor;
    }

    public boolean hasNextCursor() {
        return nextCursor != null && !nextCursor.isEmpty();
    }

    /**
     * True when the Free plan sees only 25 rows of this dataset.
     */
    @JsonProperty("preview_limited")
    public boolean isPreviewLimited() {
        return previewLimited;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QueryResponse that)) {
            return false;
        }
        return Objects.equals(rows, that.rows)
                && Objects.equals(nextCursor, that.nextCursor)
                && previewLimited == that.previewLimited;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, nextCursor, previewLimited);
    }

    @Override
    public String toString() {
        return "QueryResponse{"
                + "rows=" + rows.size()
                + ", nextCursor='" + nextCursor + '\''
                + ", previewLimited=" + previewLimited
                + '}';
    }
}
