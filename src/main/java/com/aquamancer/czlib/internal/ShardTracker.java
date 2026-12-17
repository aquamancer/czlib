package com.aquamancer.czlib.internal;

import com.aquamancer.czlib.api.event.ZenithApiStateEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApiStatus.Internal
public class ShardTracker {
//    private static final Pattern SHARD_REGEX = Pattern.compile("shard:\\s*<([-\\w])>.*");
    private static final Pattern SHARD_REGEX = Pattern.compile(".*<(?<shard>[-\\w]*)>.*");
    private static final int TICKS_UNTIL_TIMEOUT = 200;

    private static boolean listening = false;
    private static int ticksUntilTimeout = TICKS_UNTIL_TIMEOUT;
    private static @Nullable String currentShard;
    private static @Nullable String lastValidShard;

    // the server resends all recent chat messages on each shard change
    // add a delay after shard change before updating so they do not see these messages
    private static final int EVENT_DELAY_TICKS = 4;
    private static int eventDelayTicks = 0;
    private static @Nullable String queuedShard = null;

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register((client) -> onTick());
        ZenithApiStateEvents.WORLD_CHANGED.register((w) -> {
            queuedShard = null;
            eventDelayTicks = 0;
            if (currentShard != null) {
                lastValidShard = currentShard;
                currentShard = null;
            }
            if (w != null) {
                listening = true;
                ticksUntilTimeout = TICKS_UNTIL_TIMEOUT;
            }
        });
    }

    public static void onTick() {
        if (eventDelayTicks > 0) {
            eventDelayTicks--;
        }
        if (eventDelayTicks <= 0 && queuedShard != null) {
            invokeEvents();
            queuedShard = null;
        }

        // timeout protocol
        if (listening) {
            ticksUntilTimeout--;
            if (ticksUntilTimeout <= 0) {
                listening = false;
                ZenithApiStateEvents.ENTER_NON_ZENITH_SHARD.invoker().onShardChange(lastValidShard, null);
            }
        }
    }

    public static void onTabListHeader(String header) {
        if (!listening) return;
        String shard = parseShard(header);
        if (shard == null) return;
        listening = false;
        shardChanged(shard);
    }

    private static void shardChanged(String newShard) {
        queuedShard = newShard;
        eventDelayTicks = EVENT_DELAY_TICKS;
    }

    private static void invokeEvents() {
        currentShard = queuedShard;
        if (isZenithShard(currentShard)) {
            if (currentShard.equals(lastValidShard)) {
                ZenithApiStateEvents.REJOIN_ZENITH_SHARD.invoker().onRejoinZenithShard(currentShard);
            } else {
                ZenithApiStateEvents.ENTER_ZENITH_SHARD.invoker().onShardChange(lastValidShard, currentShard);
            }
        } else {
            ZenithApiStateEvents.ENTER_NON_ZENITH_SHARD.invoker().onShardChange(lastValidShard, currentShard);
        }
    }

    private static @Nullable String parseShard(String header) {
        Matcher matcher = SHARD_REGEX.matcher(header);
        if (matcher.matches()) {
            String newShard = matcher.group("shard");
            if (newShard != null && !newShard.isBlank()) {
                return newShard;
            }
        }
        return null;
    }

    public static @Nullable String getCurrentShard() {
        return currentShard;
    }

    public static boolean inZenithShard() {
        if (currentShard == null) return false;
        return currentShard.startsWith("zenith");
    }

    public static boolean isZenithShard(String shard) {
        return shard != null && shard.startsWith("zenith");
    }

    private ShardTracker() {}
}
