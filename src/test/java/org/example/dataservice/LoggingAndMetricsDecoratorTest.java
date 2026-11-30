package org.example.dataservice;

import org.example.dataservice.api.DataService;
import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.decorator.LoggingDataServiceDecorator;
import org.example.dataservice.decorator.MetricsDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingAndMetricsDecoratorTest {

    private record MetricRecord(String operation, long elapsedNanos) {
    }

    @Test
    void logsExactMessagesForAllOperations() {
        List<String> logs = new ArrayList<>();
        DataService service = new LoggingDataServiceDecorator(new InMemoryDataService(), logs::add);

        assertEquals(Optional.empty(), service.findDataByKey("k1"));
        service.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), service.findDataByKey("k1"));
        assertTrue(service.deleteData("k1"));
        assertFalse(service.deleteData("k1"));

        assertEquals(
                List.of(
                        "find key=k1 found=false",
                        "save key=k1",
                        "find key=k1 found=true",
                        "delete key=k1 deleted=true",
                        "delete key=k1 deleted=false"
                ),
                logs);
    }

    @Test
    void doesNotLogWhenDelegateThrowsAndPropagatesException() {
        List<String> logs = new ArrayList<>();
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new LoggingDataServiceDecorator(spy, logs::add);
        RuntimeException failure = new IllegalStateException("boom");

        spy.failNextWith(failure);
        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> service.saveData("k1", "v1"));

        assertSame(failure, thrown);
        assertTrue(logs.isEmpty());
    }

    @Test
    void recordsMetricOnSuccessAndOnDelegateException() {
        Queue<Long> ticks = new ArrayDeque<>(List.of(100L, 145L, 200L, 280L, 500L, 530L));
        LongSupplier fakeClock = ticks::remove;
        List<MetricRecord> metrics = new ArrayList<>();
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        DataService service = new MetricsDataServiceDecorator(
                spy,
                fakeClock,
                (op, nanos) -> metrics.add(new MetricRecord(op, nanos)));

        service.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), service.findDataByKey("k1"));

        RuntimeException failure = new IllegalStateException("delete error");
        spy.failNextWith(failure);
        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> service.deleteData("k1"));

        assertSame(failure, thrown);
        assertEquals(
                List.of(
                        new MetricRecord("save", 45L),
                        new MetricRecord("find", 80L),
                        new MetricRecord("delete", 30L)
                ),
                metrics);
    }
}