package io.dataforstartups.sdk;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class FieldDescriptor {
    private final String name;
    private final String type;
    private final List<String> values;
    private final String description;

    @JsonCreator
    public FieldDescriptor(
            @JsonProperty("name") String name,
            @JsonProperty("type") String type,
            @JsonProperty("values") List<String> values,
            @JsonProperty("description") String description) {
        this.name = name;
        this.type = type;
        this.values = values == null ? null : List.copyOf(values);
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public List<String> getValues() {
        return values;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FieldDescriptor that)) {
            return false;
        }
        return Objects.equals(name, that.name)
                && Objects.equals(type, that.type)
                && Objects.equals(values, that.values)
                && Objects.equals(description, that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, values, description);
    }

    @Override
    public String toString() {
        return "FieldDescriptor{"
                + "name='" + name + '\''
                + ", type='" + type + '\''
                + ", values=" + values
                + '}';
    }
}
