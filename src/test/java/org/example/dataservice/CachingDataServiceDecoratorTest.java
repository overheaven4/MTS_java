package org.example.dataservice;

import org.example.dataservice.api.DataService;
import org.example.dataservice.cache.CachePolicies;
import org.example.dataservice.cache.CachingDataServiceDecorator;
import org.example.dataservice.core.InMemoryDataService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CachingDataServiceDecoratorTest {

    @Test
    void cachesValuePopulatedByFirstFindAndSkipsDelegateOnSecondFind() {
        InMemoryDataService storage = new InMemoryDataService();
        storage.saveData("k1", "v1");
        SpyDataService spy = new SpyDataService(storage);
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.presentResultsOnly());

        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));
        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));
        assertEquals(1, spy.findCalls());
    }

    @Test
    void presentResultsOnlyDoesNotCacheEmptyResults() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.presentResultsOnly());

        assertEquals(Optional.empty(), cached.findDataByKey("missing"));
        assertEquals(Optional.empty(), cached.findDataByKey("missing"));
        assertEquals(2, spy.findCalls());
    }

    @Test
    void allResultsPerformsNegativeCaching() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.allResults());

        assertEquals(Optional.empty(), cached.findDataByKey("missing"));
        assertEquals(Optional.empty(), cached.findDataByKey("missing"));
        assertEquals(1, spy.findCalls());
    }

    @Test
    void saveUpdatesCacheAndDeleteInvalidatesCache() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.presentResultsOnly());

        cached.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));
        assertEquals(0, spy.findCalls());

        cached.saveData("k1", "v2");
        assertEquals(Optional.of("v2"), cached.findDataByKey("k1"));
        assertEquals(0, spy.findCalls());

        assertTrue(cached.deleteData("k1"));
        assertEquals(Optional.empty(), cached.findDataByKey("k1"));
        assertEquals(1, spy.findCalls());
    }

    @Test
    void preservesCachedEntryWhenSaveOrDeleteThrows() {
        InMemoryDataService storage = new InMemoryDataService();
        storage.saveData("k1", "v1");
        SpyDataService spy = new SpyDataService(storage);
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.presentResultsOnly());

        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));

        spy.failNextWith(new IllegalStateException("save failed"));
        assertThrows(IllegalStateException.class, () -> cached.saveData("k1", "v2"));
        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));
        assertEquals(1, spy.findCalls());

        spy.failNextWith(new IllegalStateException("delete failed"));
        assertThrows(IllegalStateException.class, () -> cached.deleteData("k1"));
        assertEquals(Optional.of("v1"), cached.findDataByKey("k1"));
        assertEquals(1, spy.findCalls());
    }

    @Test
    void throwsNullPointerExceptionWhenDelegateReturnsNullOptional() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        spy.returnNullOnFind();
        DataService cached = new CachingDataServiceDecorator(spy, CachePolicies.allResults());

        assertThrows(NullPointerException.class, () -> cached.findDataByKey("k1"));
    }
}