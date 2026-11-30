package org.example.dataservice;

import org.example.dataservice.core.InMemoryDataService;
import org.example.dataservice.event.DataEvent;
import org.example.dataservice.event.DataOperation;
import org.example.dataservice.event.DataServiceListener;
import org.example.dataservice.event.ObservableDataServiceDecorator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObservableDataServiceDecoratorTest {

    @Test
    void managesListenerRegistrationWithoutDuplicates() {
        ObservableDataServiceDecorator service =
                new ObservableDataServiceDecorator(new InMemoryDataService());
        DataServiceListener listener = event -> {
        };

        assertThrows(NullPointerException.class, () -> service.addListener(null));
        assertThrows(NullPointerException.class, () -> service.removeListener(null));

        assertTrue(service.addListener(listener));
        assertFalse(service.addListener(listener));
        assertTrue(service.removeListener(listener));
        assertFalse(service.removeListener(listener));
    }

    @Test
    void publishesEventsOnlyForSuccessfulMutations() {
        SpyDataService spy = new SpyDataService(new InMemoryDataService());
        ObservableDataServiceDecorator service = new ObservableDataServiceDecorator(spy);
        List<DataEvent> events = new ArrayList<>();
        service.addListener(events::add);

        assertEquals(Optional.empty(), service.findDataByKey("k1"));
        assertFalse(service.deleteData("k1"));
        assertTrue(events.isEmpty());

        service.saveData("k1", "v1");
        assertEquals(Optional.of("v1"), service.findDataByKey("k1"));
        assertTrue(service.deleteData("k1"));

        spy.failNextWith(new IllegalStateException("save failed"));
        assertThrows(IllegalStateException.class, () -> service.saveData("k2", "v2"));

        assertEquals(
                List.of(
                        new DataEvent(DataOperation.SAVED, "k1", Optional.of("v1")),
                        new DataEvent(DataOperation.DELETED, "k1", Optional.empty())
                ),
                events);
    }

    @Test
    void notifiesListenersInOrderAndUsesSnapshotDuringCallbackMutation() {
        ObservableDataServiceDecorator service =
                new ObservableDataServiceDecorator(new InMemoryDataService());
        List<String> calls = new ArrayList<>();

        DataServiceListener addedDuringCallback = event -> calls.add("third:" + event.key());
        DataServiceListener second = event -> calls.add("second:" + event.key());
        DataServiceListener first = new DataServiceListener() {
            @Override
            public void onDataChanged(DataEvent event) {
                calls.add("first:" + event.key());
                service.removeListener(second);
                service.addListener(addedDuringCallback);
            }
        };

        service.addListener(first);
        service.addListener(second);

        service.saveData("k1", "v1");
        service.saveData("k2", "v2");

        assertEquals(
                List.of("first:k1", "second:k1", "first:k2", "third:k2"),
                calls);
    }
}