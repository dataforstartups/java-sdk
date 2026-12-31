package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class DatasetDescription {
    private final String dataset;
    private final String title;
    private final String description;
    private final String schemaFamily;
    private final String access;
    private final String updatedAt;
    private final List<FieldDescriptor> fields;

    @JsonCreator
    public DatasetDescription(
            @JsonProperty("dataset") String dataset,
            @JsonProperty("title") String title,
            @JsonProperty("description") String description,
            @JsonProperty("schema_family") String schemaFamily,
            @JsonProperty("access") String access,
            @JsonProperty("updated_at") String updatedAt,
            @JsonProperty("fields") List<FieldDescriptor> fields) {
        this.dataset = dataset;
        this.title = title;
        this.description = description;
        this.schemaFamily = schemaFamily;
        this.access = access;
        this.updatedAt = updatedAt;
        this.fields = fields == null ? Collections.emptyList() : List.copyOf(fields);
    }

    public String getDataset() {
        return dataset;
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

    @JsonProperty("updated_at")
    public String getUpdatedAt() {
        return updatedAt;
    }

    public List<FieldDescriptor> getFields() {
        return fields;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DatasetDescription that)) {
            return false;
        }
        return Objects.equals(dataset, that.dataset)
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(schemaFamily, that.schemaFamily)
                && Objects.equals(access, that.access)
                && Objects.equals(updatedAt, that.updatedAt)
                && Objects.equals(fields, that.fields);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dataset, title, description, schemaFamily, access, updatedAt, fields);
    }

    @Override
    public String toString() {
        return "DatasetDescription{"
                + "dataset='" + dataset + '\''
                + ", title='" + title + '\''
                + ", schemaFamily='" + schemaFamily + '\''
                + ", access='" + access + '\''
                + ", updatedAt='" + updatedAt + '\''
                + ", fields=" + fields.size()
                + '}';
    }
}
