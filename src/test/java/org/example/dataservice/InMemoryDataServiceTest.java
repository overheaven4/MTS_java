package org.example.dataservice;

import org.example.dataservice.api.DataService;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.DataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryDataServiceTest {

    @Test
    void savesReplacesFindsAndDeletesValues() {
        DataService service = new InMemoryDataService();

        assertEquals(Optional.empty(), service.findDataByKey("k1"));

        service.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), service.findDataByKey("k1"));

        service.saveData("k1", "v2");
        assertEquals(Optional.of("v2"), service.findDataByKey("k1"));

        assertTrue(service.deleteData("k1"));
        assertEquals(Optional.empty(), service.findDataByKey("k1"));
        assertFalse(service.deleteData("k1"));
    }

    @Test
    void allowsBlankValuesInBaseStorage() {
        DataService service = new InMemoryDataService();

        service.saveData("k1", "   ");
        assertEquals(Optional.of("   "), service.findDataByKey("k1"));
    }

    @Test
    void rejectsNullArgumentsInBaseServiceAndBaseDecorator() {
        DataService service = new InMemoryDataService();

        assertThrows(NullPointerException.class, () -> service.findDataByKey(null));
        assertThrows(NullPointerException.class, () -> service.saveData(null, "v1"));
        assertThrows(NullPointerException.class, () -> service.saveData("k1", null));
        assertThrows(NullPointerException.class, () -> service.deleteData(null));

        assertThrows(NullPointerException.class, () -> new DataServiceDecorator(null) {
            @Override
            public Optional<String> findDataByKey(String key) {
                return delegate.findDataByKey(key);
            }

            @Override
            public void saveData(String key, String data) {
                delegate.saveData(key, data);
            }

            @Override
            public boolean deleteData(String key) {
                return delegate.deleteData(key);
            }
        });
    }
}