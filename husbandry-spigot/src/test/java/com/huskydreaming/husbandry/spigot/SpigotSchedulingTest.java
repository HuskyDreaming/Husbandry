package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Location;
import org.bukkit.entity.Pig;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class SpigotSchedulingTest {

    private static final long EVERY = 20;

    private ServerMock server;
    private WorldMock world;
    private SpigotScheduling scheduling;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        scheduling = new SpigotScheduling(MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void runsATaskForAnEntityOnTheNextTick() {
        var ran = new AtomicBoolean();

        scheduling.nextTick(pig(), () -> ran.set(true));

        assertThat(ran).isFalse();
        server.getScheduler().performOneTick();
        assertThat(ran).isTrue();
    }

    @Test
    void dropsATaskForAnEntityThatHasGone() {
        var ran = new AtomicBoolean();
        var pig = pig();

        scheduling.nextTick(pig, () -> ran.set(true));
        pig.remove();
        server.getScheduler().performOneTick();

        assertThat(ran).isFalse();
    }

    @Test
    void repeatsARoutineUntilTheEntityLeavesItsWorld() {
        var runs = new AtomicInteger();
        var stopped = new AtomicBoolean();
        var pig = pig();

        assertThat(scheduling.repeat(pig, EVERY, runs::incrementAndGet, () -> stopped.set(true))).isTrue();
        server.getScheduler().performTicks(EVERY * 2);
        assertThat(runs).hasValue(2);

        scheduling.onRemove(new EntityRemoveEvent(pig, EntityRemoveEvent.Cause.UNLOAD));
        server.getScheduler().performTicks(EVERY * 2);

        assertThat(runs).hasValue(2);
        assertThat(stopped).isTrue();
    }

    @Test
    void stopsARoutineWhoseEntityHasGoneEvenIfNoOneSaid() {
        var runs = new AtomicInteger();
        var stopped = new AtomicBoolean();
        var pig = pig();
        scheduling.repeat(pig, EVERY, runs::incrementAndGet, () -> stopped.set(true));

        pig.remove();
        server.getScheduler().performTicks(EVERY);

        assertThat(runs).hasValue(0);
        assertThat(stopped).isTrue();
    }

    @Test
    void runsSeveralRoutinesForOneEntityAndStopsThemAll() {
        var digging = new AtomicInteger();
        var looking = new AtomicInteger();
        var stopped = new AtomicInteger();
        var pig = pig();

        assertThat(scheduling.repeat(pig, EVERY, digging::incrementAndGet, stopped::incrementAndGet)).isTrue();
        assertThat(scheduling.repeat(pig, EVERY, looking::incrementAndGet, stopped::incrementAndGet)).isTrue();
        server.getScheduler().performTicks(EVERY);

        assertThat(digging).hasValue(1);
        assertThat(looking).hasValue(1);

        scheduling.onRemove(new EntityRemoveEvent(pig, EntityRemoveEvent.Cause.UNLOAD));

        assertThat(stopped).hasValue(2);
    }

    @Test
    void runsARoutineFirstAfterItsDelay() {
        var runs = new AtomicInteger();

        scheduling.repeat(pig(), 1, EVERY, runs::incrementAndGet, () -> { });
        server.getScheduler().performOneTick();

        assertThat(runs).hasValue(1);

        server.getScheduler().performTicks(EVERY);
        assertThat(runs).hasValue(2);
    }

    @Test
    void runsNoRoutineForAnEntityThatHasGone() {
        var gone = pig();
        gone.remove();

        assertThat(scheduling.repeat(gone, EVERY, () -> { }, () -> { })).isFalse();
    }

    @Test
    void runsBackgroundWorkOffTheMainThread() {
        var thread = new Thread[1];

        scheduling.background().execute(() -> thread[0] = Thread.currentThread());
        server.getScheduler().waitAsyncTasksFinished();

        assertThat(thread[0]).isNotNull().isNotSameAs(Thread.currentThread());
    }

    @Test
    void everyWorldIsOnTheOneMainThread() {
        assertThat(scheduling.hasMainThread()).isTrue();
        assertThat(scheduling.owns(world.getBlockAt(10_000, 64, 10_000))).isTrue();
    }

    private Pig pig() {
        return world.spawn(new Location(world, 0, 64, 0), Pig.class);
    }
}
