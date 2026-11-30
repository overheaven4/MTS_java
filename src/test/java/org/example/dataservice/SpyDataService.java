package org.example.dataservice;

import org.example.dataservice.api.DataService;

import java.util.Optional;

final class SpyDataService implements DataService {

    private final DataService target;
    private RuntimeException nextException;
    private boolean returnNullOnFind;
    private int findCalls;
    private int saveCalls;
    private int deleteCalls;

    SpyDataService(DataService target) {
        this.target = target;
    }

    void failNextWith(RuntimeException exception) {
        this.nextException = exception;
    }

    void returnNullOnFind() {
        this.returnNullOnFind = true;
    }

    int findCalls() {
        return findCalls;
    }

    int saveCalls() {
        return saveCalls;
    }

    int deleteCalls() {
        return deleteCalls;
    }

    int totalCalls() {
        return findCalls + saveCalls + deleteCalls;
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        findCalls++;
        throwIfConfigured();
        if (returnNullOnFind) {
            return null;
        }
        return target.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        saveCalls++;
        throwIfConfigured();
        target.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        deleteCalls++;
        throwIfConfigured();
        return target.deleteData(key);
    }

    private void throwIfConfigured() {
        if (nextException != null) {
            RuntimeException toThrow = nextException;
            nextException = null;
            throw toThrow;
        }
    }
}