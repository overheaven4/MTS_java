package org.example.dataservice.decorator;

import org.example.dataservice.api.DataService;

import java.util.Objects;
import java.util.Optional;

public final class ValidationDataServiceDecorator extends DataServiceDecorator {

    private static final int MAX_DATA_LENGTH = 1000;

    public ValidationDataServiceDecorator(DataService delegate) {
        super(delegate);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        validateKey(key);
        return Objects.requireNonNull(delegate.findDataByKey(key), "delegate returned null Optional");
    }

    @Override
    public void saveData(String key, String data) {
        validateKey(key);
        validateData(data);
        delegate.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        validateKey(key);
        return delegate.deleteData(key);
    }

    private static void validateKey(String key) {
        Objects.requireNonNull(key, "key must not be null");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be empty or blank");
        }
    }

    private static void validateData(String data) {
        Objects.requireNonNull(data, "data must not be null");
        if (data.isBlank()) {
            throw new IllegalArgumentException("data must not be empty or blank");
        }
        if (data.length() > MAX_DATA_LENGTH) {
            throw new IllegalArgumentException("data length must not exceed " + MAX_DATA_LENGTH);
        }
    }
}