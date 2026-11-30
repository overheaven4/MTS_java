package org.example.dataservice;

import org.example.dataservice.api.DataService;
import org.example.dataservice.cache.CachePolicies;
import org.example.dataservice.cache.CachingDataServiceDecorator;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.LoggingDataServiceDecorator;
import org.example.dataservice.decorator.MetricsDataServiceDecorator;
import org.example.dataservice.decorator.ValidationDataServiceDecorator;
import org.example.dataservice.event.DataEvent;
import org.example.dataservice.event.DataOperation;
import org.example.dataservice.event.ObservableDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataServiceIntegrationTest {

    private record MetricRecord(String operation, long elapsedNanos) {
    }

    @Test
    void validSavePassesThroughEntireChain() {
        List<String> logs = new ArrayList<>();
        List<MetricRecord> metrics = new ArrayList<>();
        List<DataEvent> events = new ArrayList<>();
        AtomicLong tick = new AtomicLong(1000L);

        DataService storage = new InMemoryDataService();
        DataService cached = new CachingDataServiceDecorator(storage, CachePolicies.presentResultsOnly());
        ObservableDataServiceDecorator observable = new ObservableDataServiceDecorator(cached);
        observable.addListener(events::add);

        DataService service = new ValidationDataServiceDecorator(
                new LoggingDataServiceDecorator(
                        new MetricsDataServiceDecorator(
                                observable,
                                () -> tick.addAndGet(50L),
                                (op, nanos) -> metrics.add(new MetricRecord(op, nanos))
                        ),
                        logs::add
                )
        );

        service.saveData("k1", "v1");

        assertEquals(List.of("save key=k1"), logs);
        assertEquals(List.of(new MetricRecord("save", 50L)), metrics);
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "k1", Optional.of("v1"))), events);
    }

    @Test
    void invalidCallIsRejectedBeforeLoggingMetricsAndEvents() {
        List<String> logs = new ArrayList<>();
        List<MetricRecord> metrics = new ArrayList<>();
        List<DataEvent> events = new ArrayList<>();

        DataService storage = new InMemoryDataService();
        DataService cached = new CachingDataServiceDecorator(storage, CachePolicies.presentResultsOnly());
        ObservableDataServiceDecorator observable = new ObservableDataServiceDecorator(cached);
        observable.addListener(events::add);

        DataService service = new ValidationDataServiceDecorator(
                new LoggingDataServiceDecorator(
                        new MetricsDataServiceDecorator(
                                observable,
                                () -> 0L,
                                (op, nanos) -> metrics.add(new MetricRecord(op, nanos))
                        ),
                        logs::add
                )
        );

        assertThrows(IllegalArgumentException.class, () -> service.saveData("   ", "v1"));
        assertTrue(logs.isEmpty());
        assertTrue(metrics.isEmpty());
        assertTrue(events.isEmpty());
    }

    @Test
    void deleteInvalidatesCachePublishesEventAndNextFindReturnsEmpty() {
        List<DataEvent> events = new ArrayList<>();
        SpyDataService spyStorage = new SpyDataService(new InMemoryDataService());
        DataService cached = new CachingDataServiceDecorator(spyStorage, CachePolicies.presentResultsOnly());
        ObservableDataServiceDecorator observable = new ObservableDataServiceDecorator(cached);
        observable.addListener(events::add);

        DataService service = new ValidationDataServiceDecorator(
                new LoggingDataServiceDecorator(
                        new MetricsDataServiceDecorator(observable, () -> 0L, (op, nanos) -> {
                        }),
                        msg -> {
                        }
                )
        );

        service.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), service.findDataByKey("k1"));
        assertEquals(0, spyStorage.findCalls());

        assertTrue(service.deleteData("k1"));
        assertEquals(Optional.empty(), service.findDataByKey("k1"));
        assertEquals(1, spyStorage.findCalls());
        assertEquals(
                List.of(
                        new DataEvent(DataOperation.SAVED, "k1", Optional.of("v1")),
                        new DataEvent(DataOperation.DELETED, "k1", Optional.empty())
                ),
                events);
    }
}