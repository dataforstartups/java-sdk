package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class DatasetSummary {
    private final String id;
    private final String title;
    private final String description;
    private final String schemaFamily;
    private final String access;
    private final List<String> fields;
    private final String updatedAt;

    @JsonCreator
    public DatasetSummary(
            @JsonProperty("id") String id,
            @JsonProperty("title") String title,
            @JsonProperty("description") String description,
            @JsonProperty("schema_family") String schemaFamily,
            @JsonProperty("access") String access,
            @JsonProperty("fields") List<String> fields,
            @JsonProperty("updated_at") String updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.schemaFamily = schemaFamily;
        this.access = access;
        this.fields = fields == null ? Collections.emptyList() : List.copyOf(fields);
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    @JsonProperty("schema_family")
    public String getSchemaFamily() {
        return schemaFamily;
    }

    /**
     * {@code free}, or {@code paid} when the Free plan gets only 25 rows of it.
     */
    public String getAccess() {
        return access;
    }

    public List<String> getFields() {
        return fields;
    }

    @JsonProperty("updated_at")
    public String getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DatasetSummary that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(schemaFamily, that.schemaFamily)
                && Objects.equals(access, that.access)
                && Objects.equals(fields, that.fields)
                && Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, schemaFamily, access, fields, updatedAt);
    }

    @Override
    public String toString() {
        return "DatasetSummary{"
                + "id='" + id + '\''
                + ", title='" + title + '\''
                + ", schemaFamily='" + schemaFamily + '\''
                + ", access='" + access + '\''
                + ", updatedAt='" + updatedAt + '\''
                + '}';
    }
}
