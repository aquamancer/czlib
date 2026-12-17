package com.aquamancer.czlib.api.event;

import com.aquamancer.czlib.api.abils.Spec;
import com.aquamancer.czlib.api.bosses.Boss;
import com.aquamancer.czlib.api.rooms.Room;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.world.ClientWorld;
import org.jetbrains.annotations.Nullable;

public class ZenithApiStateEvents {
    public static final Event<TreeSelectEvent> TREE_SELECT = EventFactory.createArrayBacked(
            TreeSelectEvent.class,
            (listeners) -> {
                return (spec) -> {
                    for (TreeSelectEvent listener : listeners) {
                        listener.onTreeSelect(spec);
                    }
                };
            }
    );
    public static final Event<RoomSpawned> ROOM_SPAWNED = EventFactory.createArrayBacked(
            RoomSpawned.class,
            (listeners) -> {
                return (room, wildcard, previousRoom, previousWildcard, previousNum) -> {
                    for (RoomSpawned listener : listeners) {
                        listener.onRoomSpawned(room, wildcard, previousRoom, previousWildcard, previousNum);
                    }
                };
            }
    );
    public static final Event<RoomReward> ROOM_REWARD = EventFactory.createArrayBacked(
            RoomReward.class,
            (listeners) -> {
                return (room, wildcard) -> {
                    for (RoomReward listener : listeners) {
                        listener.onRoomReward(room, wildcard);
                    }
                };
            }
    );
    public static final Event<BossEvent> BOSS_SPAWNED = EventFactory.createArrayBacked(
            BossEvent.class,
            (listeners) -> {
                return (boss) -> {
                    for (BossEvent listener : listeners) {
                        listener.onBossEvent(boss);
                    }
                };
            }
    );
    public static final Event<FloorEvent> FLOOR_CLEARED = EventFactory.createArrayBacked(
            FloorEvent.class,
            (listeners) -> {
                return (floor) -> {
                    for (FloorEvent listener : listeners) {
                        listener.onFloorEvent(floor);
                    }
                };
            }
    );
    public static final Event<FloorEvent> SENT_TO_NEXT_FLOOR = EventFactory.createArrayBacked(
            FloorEvent.class,
            (listeners) -> {
                return (floor) -> {
                    for (FloorEvent listener : listeners) {
                        listener.onFloorEvent(floor);
                    }
                };
            }
    );
    public static final Event<GraveSpawned> GRAVE_SPAWNED = EventFactory.createArrayBacked(
            GraveSpawned.class,
            (listeners) -> {
                return (deadPlayer) -> {
                    for (GraveSpawned listener : listeners) {
                        listener.onGraveSpawn(deadPlayer);
                    }
                };
            }
    );
    public static final Event<SentToLootroom> SENT_TO_LOOTROOM = EventFactory.createArrayBacked(
            SentToLootroom.class,
            (listeners) -> {
                return (treasure, beatZenith) -> {
                    for (SentToLootroom listener : listeners) {
                        listener.onSentToLootroom(treasure, beatZenith);
                    }
                };
            }
    );
    public static final Event<ShardChangeEvent> ENTER_ZENITH_SHARD = EventFactory.createArrayBacked(
            ShardChangeEvent.class,
            (listeners) -> {
                return (previous, current) -> {
                    for (ShardChangeEvent listener : listeners) {
                        listener.onShardChange(previous, current);
                    }
                };
            }
    );
    public static final Event<ShardChangeEvent> ENTER_NON_ZENITH_SHARD = EventFactory.createArrayBacked(
            ShardChangeEvent.class,
            (listeners) -> {
                return (previous, current) -> {
                    for (ShardChangeEvent listener : listeners) {
                        listener.onShardChange(previous, current);
                    }
                };
            }
    );
    public static final Event<RejoinZenithShard> REJOIN_ZENITH_SHARD = EventFactory.createArrayBacked(
            RejoinZenithShard.class,
            (listeners) -> {
                return (shard) -> {
                    for (RejoinZenithShard listener : listeners) {
                        listener.onRejoinZenithShard(shard);
                    }
                };
            }
    );
    public static final Event<WorldChangeEvent> WORLD_CHANGED = EventFactory.createArrayBacked(
            WorldChangeEvent.class,
            (listeners) -> {
                return (newWorld) -> {
                    for (WorldChangeEvent listener : listeners) {
                        listener.onWorldChange(newWorld);
                    }
                };
            }
    );

    @FunctionalInterface
    public interface TreeSelectEvent {
        void onTreeSelect(Spec spec);
    }
    @FunctionalInterface
    public interface RoomSpawned {
        void onRoomSpawned(Room room, boolean isWildcard, Room previousRoom, boolean previousWildcard, int previousRoomNumber);
    }
    @FunctionalInterface
    public interface RoomReward {
        void onRoomReward(Room room, boolean isWildcard);
    }
    @FunctionalInterface
    public interface FloorEvent {
        void onFloorEvent(int floor);
    }
    @FunctionalInterface
    public interface BossEvent {
        void onBossEvent(Boss boss);
    }
    @FunctionalInterface
    public interface WorldChangeEvent {
        void onWorldChange(@Nullable ClientWorld newWorld);
    }
    @FunctionalInterface
    public interface ShardChangeEvent {
        void onShardChange(String previous, String current);
    }
    @FunctionalInterface
    public interface RejoinZenithShard {
        void onRejoinZenithShard(String shard);
    }
    @FunctionalInterface
    public interface GraveSpawned {
        void onGraveSpawn(String deadPlayer);
    }
    @FunctionalInterface
    public interface SentToLootroom {
        void onSentToLootroom(int treasureScore, boolean beatZenith);
    }
}
