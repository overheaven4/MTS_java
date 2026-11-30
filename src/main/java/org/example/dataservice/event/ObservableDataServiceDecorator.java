package org.example.dataservice.event;

import org.example.dataservice.api.DataService;
import org.example.dataservice.decorator.DataServiceDecorator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ObservableDataServiceDecorator extends DataServiceDecorator {

    private final List<DataServiceListener> listeners = new ArrayList<>();

    public ObservableDataServiceDecorator(DataService delegate) {
        super(delegate);
    }

    public boolean addListener(DataServiceListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        if (listeners.contains(listener)) {
            return false;
        }
        return listeners.add(listener);
    }

    public boolean removeListener(DataServiceListener listener) {
        Objects.requireNonNull(listener, "listener must not be null");
        return listeners.remove(listener);
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        return Objects.requireNonNull(delegate.findDataByKey(key), "delegate returned null Optional");
    }

    @Override
    public void saveData(String key, String data) {
        delegate.saveData(key, data);
        notifyListeners(new DataEvent(DataOperation.SAVED, key, Optional.of(data)));
    }

    @Override
    public boolean deleteData(String key) {
        boolean deleted = delegate.deleteData(key);
        if (deleted) {
            notifyListeners(new DataEvent(DataOperation.DELETED, key, Optional.empty()));
        }
        return deleted;
    }

    private void notifyListeners(DataEvent event) {
        for (DataServiceListener listener : List.copyOf(listeners)) {
            listener.onDataChanged(event);
        }
    }
}