package org.example.dataservice.decorator;

import org.example.dataservice.api.DataService;
import org.example.dataservice.sink.MetricSink;

import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

public final class MetricsDataServiceDecorator extends DataServiceDecorator {

    private final LongSupplier nanoTime;
    private final MetricSink metricSink;

    public MetricsDataServiceDecorator(
            DataService delegate,
            LongSupplier nanoTime,
            MetricSink metricSink) {
        super(delegate);
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime must not be null");
        this.metricSink = Objects.requireNonNull(metricSink, "metricSink must not be null");
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        long start = nanoTime.getAsLong();
        try {
            return Objects.requireNonNull(delegate.findDataByKey(key), "delegate returned null Optional");
        } finally {
            metricSink.record("find", nanoTime.getAsLong() - start);
        }
    }

    @Override
    public void saveData(String key, String data) {
        long start = nanoTime.getAsLong();
        try {
            delegate.saveData(key, data);
        } finally {
            metricSink.record("save", nanoTime.getAsLong() - start);
        }
    }

    @Override
    public boolean deleteData(String key) {
        long start = nanoTime.getAsLong();
        try {
            return delegate.deleteData(key);
        } finally {
            metricSink.record("delete", nanoTime.getAsLong() - start);
        }
    }
}