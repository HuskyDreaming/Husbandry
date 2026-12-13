package com.huskydreaming.husbandry.core.concurrent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SerialExecutorTest {

    /** Collects what the executor hands to the platform, so a test decides when and where it runs. */
    private final List<Runnable> platform = new ArrayList<>();

    @Test
    void runsTasksOneAtATimeInTheOrderGivenOnAPoolThatRunsInParallel() throws InterruptedException {
        var serial = new SerialExecutor(ForkJoinPool.commonPool());
        var order = Collections.synchronizedList(new ArrayList<Integer>());
        var running = new AtomicInteger();
        var overlapped = new AtomicBoolean();

        for (int number = 0; number < 1000; number++) {
            int task = number;
            serial.execute(() -> {
                if (running.incrementAndGet() > 1) {
                    overlapped.set(true);
                }
                order.add(task);
                running.decrementAndGet();
            });
        }

        assertThat(serial.close(Duration.ofSeconds(10))).isTrue();
        assertThat(overlapped).isFalse();
        assertThat(order).containsExactlyElementsOf(IntStream.range(0, 1000).boxed().toList());
    }

    @Test
    void handsItsQueueToThePlatformInsteadOfStartingThreads() {
        var serial = new SerialExecutor(platform::add);
        var ran = new ArrayList<String>();

        serial.execute(() -> ran.add("first"));
        serial.execute(() -> ran.add("second"));

        assertThat(ran).isEmpty();
        assertThat(platform).hasSize(1);
        platform.getFirst().run();
        assertThat(ran).containsExactly("first", "second");
    }

    @Test
    void closingRunsWhatThePlatformNeverGotToOnTheCallingThread() throws InterruptedException {
        var serial = new SerialExecutor(platform::add);
        var threads = new ArrayList<Thread>();
        serial.execute(() -> threads.add(Thread.currentThread()));

        assertThat(serial.close(Duration.ZERO)).isTrue();

        assertThat(threads).containsExactly(Thread.currentThread());
        platform.getFirst().run();
        assertThat(threads).hasSize(1);
    }

    @Test
    void closingWaitsForTheTaskRunningNow() throws InterruptedException {
        var serial = new SerialExecutor(platform::add);
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var ran = Collections.synchronizedList(new ArrayList<String>());
        serial.execute(() -> {
            started.countDown();
            awaitQuietly(release);
            ran.add("slow");
        });
        serial.execute(() -> ran.add("queued"));
        var worker = Thread.ofPlatform().start(platform.getFirst());
        started.await();

        assertThat(serial.close(Duration.ofMillis(50))).isFalse();
        release.countDown();
        assertThat(serial.close(Duration.ofSeconds(5))).isTrue();
        worker.join();

        assertThat(ran).containsExactly("slow", "queued");
    }

    @Test
    void refusesTasksOnceClosed() throws InterruptedException {
        var serial = new SerialExecutor(platform::add);

        serial.close(Duration.ZERO);

        assertThatThrownBy(() -> serial.execute(() -> { })).isInstanceOf(RejectedExecutionException.class);
    }

    @Test
    void aTaskThatFailsIsReportedAndTheTasksAfterItStillRun() throws InterruptedException {
        var serial = new SerialExecutor(platform::add);
        var ran = new ArrayList<String>();
        var failures = new ArrayList<Throwable>();
        serial.execute(() -> {
            throw new IllegalStateException("broken");
        });
        serial.execute(() -> ran.add("after"));

        var worker = Thread.ofPlatform().unstarted(platform.getFirst());
        worker.setUncaughtExceptionHandler((_, failure) -> failures.add(failure));
        worker.start();
        worker.join();

        assertThat(failures).singleElement().isInstanceOf(IllegalStateException.class);
        assertThat(ran).containsExactly("after");
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
