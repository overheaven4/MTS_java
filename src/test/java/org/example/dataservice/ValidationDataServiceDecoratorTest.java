package org.example.dataservice;

import org.example.dataservice.api.DataService;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.ValidationDataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationDataServiceDecoratorTest {

    @Test
    void rejectsNullKeyAndNullDataWithoutCallingDelegate() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new ValidationDataServiceDecorator(spy);

        assertThrows(NullPointerException.class, () -> service.findDataByKey(null));
        assertThrows(NullPointerException.class, () -> service.saveData(null, "value"));
        assertThrows(NullPointerException.class, () -> service.saveData("key", null));
        assertThrows(NullPointerException.class, () -> service.deleteData(null));
        assertEquals(0, spy.totalCalls());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t\n"})
    void rejectsBlankKeyOnAllMethodsWithoutCallingDelegate(String invalidKey) {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new ValidationDataServiceDecorator(spy);

        assertThrows(IllegalArgumentException.class, () -> service.findDataByKey(invalidKey));
        assertThrows(IllegalArgumentException.class, () -> service.saveData(invalidKey, "value"));
        assertThrows(IllegalArgumentException.class, () -> service.deleteData(invalidKey));
        assertEquals(0, spy.totalCalls());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t\n"})
    void rejectsBlankDataOnSaveWithoutCallingDelegate(String invalidData) {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new ValidationDataServiceDecorator(spy);

        assertThrows(IllegalArgumentException.class, () -> service.saveData("key", invalidData));
        assertEquals(0, spy.totalCalls());
    }

    @Test
    void allowsDataOfLength1000AndRejectsLength1001() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new ValidationDataServiceDecorator(spy);
        String validData = "a".repeat(1000);
        String tooLongData = "a".repeat(1001);

        service.saveData("key", validData);
        assertEquals(1, spy.saveCalls());
        assertEquals(Optional.of(validData), service.findDataByKey("key"));

        assertThrows(IllegalArgumentException.class, () -> service.saveData("key", tooLongData));
        assertEquals(1, spy.saveCalls());
    }
}