package com.huskydreaming.husbandry.core.concurrent;

import org.jspecify.annotations.NonNull;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Runs tasks one at a time, in the order they were given, on another executor's threads.
 *
 * <p>It creates no threads of its own. On a server it hands work to the platform's scheduler, which may run tasks in
 * parallel; this keeps them in order, so a write never overtakes the one before it.
 *
 * <p>A task that throws is reported to its thread's uncaught exception handler, and the tasks after it still run.
 */
public final class SerialExecutor implements Executor {

    private final Executor platform;
    private final Deque<Runnable> queue = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition taskFinished = lock.newCondition();

    /** Whether the platform has been asked to run the queue and hasn't finished. */
    private boolean scheduled;
    /** Whether a task is running on the platform's thread right now. */
    private boolean running;
    private boolean closed;

    public SerialExecutor(Executor platform) {
        this.platform = Objects.requireNonNull(platform, "platform");
    }

    /** @throws RejectedExecutionException once {@link #close(Duration)} has been called */
    @Override
    public void execute(@NonNull Runnable task) {
        Objects.requireNonNull(task, "task");
        boolean schedule;
        lock.lock();
        try {
            if (closed) {
                throw new RejectedExecutionException("This executor has been closed");
            }
            queue.add(task);
            schedule = !scheduled;
            scheduled = true;
        } finally {
            lock.unlock();
        }
        if (schedule) {
            try {
                platform.execute(this::runQueue);
            } catch (RuntimeException exception) {
                lock.lock();
                try {
                    scheduled = false;
                    queue.remove(task);
                } finally {
                    lock.unlock();
                }
                throw exception;
            }
        }
    }

    /**
     * Stops taking tasks and finishes the ones already given. It waits for the task running now, then runs the rest on
     * the calling thread: when a server shuts down, its scheduler may stop before getting to them.
     *
     * @return false if the task running now didn't finish in time. The tasks after it stay queued, and calling this
     *         again runs them.
     */
    public boolean close(Duration timeout) throws InterruptedException {
        List<Runnable> remaining;
        lock.lock();
        try {
            closed = true;
            long nanos = timeout.toNanos();
            while (running) {
                if (nanos <= 0) {
                    return false;
                }
                nanos = taskFinished.awaitNanos(nanos);
            }
            remaining = List.copyOf(queue);
            queue.clear();
        } finally {
            lock.unlock();
        }
        remaining.forEach(SerialExecutor::runSafely);
        return true;
    }

    private void runQueue() {
        while (true) {
            Runnable task;
            lock.lock();
            try {
                if (closed || queue.isEmpty()) {
                    scheduled = false;
                    return;
                }
                task = queue.poll();
                running = true;
            } finally {
                lock.unlock();
            }
            try {
                runSafely(task);
            } finally {
                lock.lock();
                try {
                    running = false;
                    taskFinished.signalAll();
                } finally {
                    lock.unlock();
                }
            }
        }
    }

    private static void runSafely(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException exception) {
            var thread = Thread.currentThread();
            thread.getUncaughtExceptionHandler().uncaughtException(thread, exception);
        }
    }
}
