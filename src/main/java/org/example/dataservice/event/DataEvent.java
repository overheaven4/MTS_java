package org.example.dataservice.event;

import java.util.Objects;
import java.util.Optional;

public record DataEvent(
        DataOperation operation,
        String key,
        Optional<String> value) {

    public DataEvent {
        Objects.requireNonNull(operation, "operation must not be null");
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        if (operation == DataOperation.SAVED && value.isEmpty()) {
            throw new IllegalArgumentException("SAVED event must contain a value");
        }
        if (operation == DataOperation.DELETED && value.isPresent()) {
            throw new IllegalArgumentException("DELETED event must have an empty value");
        }
    }
}