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
    private final List<String> fields;
    private final String updatedAt;

    @JsonCreator
    public DatasetSummary(
            @JsonProperty("id") String id,
            @JsonProperty("title") String title,
            @JsonProperty("description") String description,
            @JsonProperty("schema_family") String schemaFamily,
            @JsonProperty("fields") List<String> fields,
            @JsonProperty("updated_at") String updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.schemaFamily = schemaFamily;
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
                && Objects.equals(fields, that.fields)
                && Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, schemaFamily, fields, updatedAt);
    }

    @Override
    public String toString() {
        return "DatasetSummary{"
                + "id='" + id + '\''
                + ", title='" + title + '\''
                + ", schemaFamily='" + schemaFamily + '\''
                + ", updatedAt='" + updatedAt + '\''
                + '}';
    }
}
