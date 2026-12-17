package com.aquamancer.czlib.internal;

import com.aquamancer.czlib.api.ZenithApi;
import com.aquamancer.czlib.api.event.ZenithApiStateEvents;
import com.aquamancer.czlib.api.rooms.Room;
import com.aquamancer.czlib.api.screens.ZenithScreen;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.ButtonBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;
import java.util.stream.Stream;

@ApiStatus.Internal
public class UpdateManager {
    private static UpdateManager INSTANCE;

    private boolean enabled = false;
    private Map<String, Integer> headNames = new HashMap<>(4);
    private int lastScreenSyncId = 0;

    // trinket open
    private static final int CHAT_UPDATE_DELAY_TICKS = 2*20;
    private static final int MIN_TICKS_BETWEEN_FULL_UPDATE = 8*20;
    private int ticksUntilUpdate = CHAT_UPDATE_DELAY_TICKS;
    private int ticksSinceFullUpdate = 0;

    // parsing inventory packets
    private static final int MIN_TICKS_BETWEEN_PARSE = 1;
    private final Map<String, Integer> ticksSinceParse = new HashMap<>(4);

    // vzc open
    private static final int VZC_POLL_DELAY_TICKS = 21;
    private int ticksUntilVzcPoll = VZC_POLL_DELAY_TICKS;
    private final Set<String> vzcQueue = new LinkedHashSet<>();
    // vzc close
    private static final int CLOSE_VZC_DELAY_TICKS = 2;
    private int ticksUntilCloseVzc = -1;

    // don't update on a close screen packet since the server might reopen another screen immediately after
    private String lastScreenTitle = "";
    private static final int ABILITY_SELECT_DELAY_TICKS = 3;
    private int abilitySelectDelayTicks = 0;

    // don't update after the player right-clicks a minecraft:button
    private static final int BUTTON_PRESS_DELAY_TICKS = 20;
    private int buttonPressDelayTicks = 0;

    public static void init() {
        ZenithApiStateEvents.WORLD_CHANGED.register((w) -> {
            getInstance().onWorldChange();
        });
        ClientTickEvents.START_CLIENT_TICK.register((client) -> {
            getInstance().onTick();
        });
        ZenithApiStateEvents.ENTER_ZENITH_SHARD.register((p, c) -> {
            getInstance().enabled = true;
        });
        ZenithApiStateEvents.REJOIN_ZENITH_SHARD.register((c) -> {
            getInstance().enabled = true;
        });
        ZenithApiStateEvents.ENTER_NON_ZENITH_SHARD.register((p, c) -> {
            getInstance().ticksSinceParse.clear();
            getInstance().headNames.clear();
            getInstance().vzcQueue.clear();
            getInstance().enabled = false;
        });
        ZenithApiStateEvents.SENT_TO_LOOTROOM.register((t, b) -> {
            getInstance().ticksSinceParse.clear();
            getInstance().headNames.clear();
            getInstance().enabled = false;
        });
        ZenithApiStateEvents.TREE_SELECT.register((spec) -> {
            if (!getInstance().enabled) return;
            getInstance().updateSelf();
        });
        ZenithApiStateEvents.ROOM_SPAWNED.register((r, w, previousRoom, pw, pn) -> {
            if (!getInstance().enabled) return;
            if (previousRoom == Room.UTILITY) return;  // prevent spam

            // for 6-player mode open with spacing to avoid getting kicked
            if (getInstance().headNames.size() > 4 && r != Room.ABILITY_SELECT && r != Room.UTILITY && r != Room.BOSS_CLEANSE) {
                getInstance().openVzcWithSpacing(getInstance().headNames.keySet());
                return;
            }

            getInstance().openVzc(getInstance().headNames.keySet());
        });
    }

    // update rules
    public void onManualScreenClose(Screen closedScreen) {
        if (!enabled) return;
        if (closedScreen == null) return;
        if (closedScreen instanceof InventoryScreen) return;
        if (ZenithApi.getInstance().getCurrentRoomType() == Room.TREE_SELECT) return;
        String title = closedScreen.getTitle().getString();
        if (title.equals("Current Abilities")) return;

        this.updateSelf();
    }

    public void onActionBarMessage(Text message) {
        if (!enabled) return;

        switch (message.getString()) {
            case "Ability removed!" -> {
                ZenithApi.getInstance().cleansed();
                this.updateSelf();
            }
            case "Ability mutated!" -> {
                ZenithApi.getInstance().mutated();
                this.updateSelf();
            }
        }
    }

    public void onZenithChatMessage() {
        if (!enabled) return;
        if (!ShardTracker.inZenithShard()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        int randomDelay = (headNames.size() > 4) ? 40 : 20;
        this.ticksUntilUpdate = CHAT_UPDATE_DELAY_TICKS + (int) (Math.random() * randomDelay);
    }

    /** Called on durability changes so use care */
    public void onArmorChange(EntityEquipmentUpdateS2CPacket packet) {
        if (!enabled) return;
        Room currentRoom = ZenithApi.getInstance().getCurrentRoomType();
        if (currentRoom != Room.BOSS_CLEANSE && currentRoom != Room.BOSS) return;
        if (ZenithApi.getInstance().isFloorBossAlive()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        Entity entity = client.world.getEntityById(packet.getId());
        if (!(entity instanceof PlayerEntity player)) return;
        String name = player.getName().getString();
        if (!ZenithApi.getInstance().isPartyMember(name)) return;
        List<Pair<EquipmentSlot, ItemStack>> changed = packet.getEquipmentList();
        if (changed.size() <= 2) return;  // magic number from testing to filter out durability changes
//        if (changed.size() == 1 && changed.get(0).getFirst() == EquipmentSlot.MAINHAND) return;
        Stream<ItemStack> stacks = changed.stream().map(Pair::getSecond);
        if (stacks.allMatch(ItemStack::isEmpty)) return;

        openVzcWithSpacing(Collections.singleton(name));
    }

    public void onArmoryCharmSwap() {
        if (!enabled) return;
        openVzcWithSpacing(SelfIdentifier.getSelfName());
    }

    public void onRebirth(String player) {
        if (!enabled) return;
        update(player);
    }

    public void onCloseScreenPacket(CloseScreenS2CPacket packet) {
        if (!enabled) return;
        if (packet.getSyncId() != lastScreenSyncId) return;
        ZenithScreen lastScreen = ZenithScreen.from(lastScreenTitle).orElse(null);
        if (lastScreen != ZenithScreen.ABILITY && lastScreen != ZenithScreen.UPGRADE && lastScreen != ZenithScreen.TRINKET) return;
        abilitySelectDelayTicks = ABILITY_SELECT_DELAY_TICKS;
    }

    public void onInteractBlock(BlockHitResult hitResult) {
        if (!enabled) return;
        Room currentRoom = ZenithApi.getInstance().getCurrentRoomType();
        if (currentRoom == Room.TREE_SELECT || currentRoom == Room.ABILITY_SELECT) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        Block block = client.world.getBlockState(hitResult.getBlockPos()).getBlock();
        if (block instanceof ButtonBlock) {
            buttonPressDelayTicks = BUTTON_PRESS_DELAY_TICKS;
        }
    }

    private void onTick() {
        if (!enabled) return;
        if (!ShardTracker.inZenithShard()) return;

        if (ticksUntilCloseVzc == 0) {
            sendPacket(new CloseHandledScreenC2SPacket(this.lastScreenSyncId));
            ticksUntilCloseVzc--;
        } else if (ticksUntilCloseVzc > 0) {
            ticksUntilCloseVzc--;
        }

        for (Map.Entry<String, Integer> entry : ticksSinceParse.entrySet()) {
            entry.setValue(entry.getValue() + 1);
        }

        if (abilitySelectDelayTicks > 0) {
            abilitySelectDelayTicks--;
        }

        if (buttonPressDelayTicks > 0) {
            buttonPressDelayTicks--;
        }

        if (ticksUntilVzcPoll <= 0) {
            if (!vzcQueue.isEmpty()) {
                // vzcQueue is a LinkedHashSet which preserves order
                Iterator<String> iterator = vzcQueue.iterator();
                String head = iterator.next();
                iterator.remove();
                openVzc(Collections.singleton(head));
                ticksUntilVzcPoll = VZC_POLL_DELAY_TICKS + (int) (Math.random() * 4);
            }
        } else {
            ticksUntilVzcPoll--;
        }

        if (ticksUntilUpdate == 0) {
            this.updateAll();
            ticksUntilUpdate--;  // go to -1 to indicate idling
        } else if (ticksUntilUpdate > 0) {
            ticksUntilUpdate--;
        }
        ticksSinceFullUpdate++;
    }

    public boolean shouldParseTrinketPacket(String player) {
        Integer elapsed = ticksSinceParse.get(player);
        if (elapsed == null) {
            ticksSinceParse.put(player, 0);
            return true;
        } else {
            if (elapsed >= MIN_TICKS_BETWEEN_PARSE) {
                ticksSinceParse.put(player, 0);  // assume parser will parse
                return true;
            }
        }
        return false;
    }

    public static UpdateManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new UpdateManager();
        }
        return INSTANCE;
    }

    public void onOpenScreenPacket(OpenScreenS2CPacket packet) {
        this.lastScreenSyncId = packet.getSyncId();
        this.lastScreenTitle = packet.getName().getString();
        this.abilitySelectDelayTicks = 0;
        this.buttonPressDelayTicks = 0;
    }

    private void onWorldChange() {
        this.lastScreenSyncId = 0;
    }

    void setHeadNames(Map<String, Integer> slotMapping) {
        this.headNames = slotMapping;
    }

    private void updateAll() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        if (client.currentScreen instanceof HandledScreen) return;
        if (ScreenCanceler.isCancelingScreens()) return;
        if (ticksUntilCloseVzc >= 0) return;
        Room room = ZenithApi.getInstance().getCurrentRoomType();
        if (room == Room.TREE_SELECT || room == Room.UTILITY) return;
        if (ZenithApi.getInstance().roomRewardFound()) return;
        if (ticksSinceFullUpdate < MIN_TICKS_BETWEEN_FULL_UPDATE) {
            ticksUntilUpdate = MIN_TICKS_BETWEEN_FULL_UPDATE - ticksSinceFullUpdate;
            return;
        }
        if (abilitySelectDelayTicks > 0) return;
        if (this.buttonPressDelayTicks > 0) return;
        if (isLookingAtButton() && room != Room.TREE_SELECT && room != Room.ABILITY_SELECT) return;

        int trinketSlot = TrinketLocator.getTrinketSlot();
        Set<Integer> slotsToClick = new HashSet<>(headNames.values());
        slotsToClick.remove(SelfIdentifier.getSelfHeadSlot());
        this.lastScreenSyncId = TrinketOpener.openAndClickHeads(slotsToClick, trinketSlot, this.lastScreenSyncId);
        this.ticksUntilUpdate = -1;
        this.ticksSinceFullUpdate = 0;
    }

    private void update(String player) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        if (client.currentScreen instanceof HandledScreen) return;
        if (ScreenCanceler.isCancelingScreens()) return;
        if (ticksUntilCloseVzc >= 0) return;

        Set<Integer> slotsToClick;
        if (SelfIdentifier.isSelf(player)) {
            slotsToClick = null;
        } else {
            Integer headSlot = headNames.get(player);
            if (headSlot == null) return;
            slotsToClick = Set.of(headSlot);
        }

        int trinketSlot = TrinketLocator.getTrinketSlot();
        if (trinketSlot == -1) {
            return;
        }
        this.lastScreenSyncId = TrinketOpener.openAndClickHeads(slotsToClick, trinketSlot, this.lastScreenSyncId);
    }

    private void updateSelf() {
        this.update(SelfIdentifier.getSelfName());
    }

    /** Note that insertion order is not affected if an element is re-inserted into the LinkedHashSet */
    private void openVzcWithSpacing(String name) {
        this.vzcQueue.add(name);
    }

    /** Note that insertion order is not affected if an element is re-inserted into the LinkedHashSet */
    private void openVzcWithSpacing(Collection<String> names) {
        this.vzcQueue.addAll(names);
    }

    private void openVzc(Collection<String> names) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        if (client.currentScreen instanceof HandledScreen) return;
        if (ScreenCanceler.isCancelingScreens()) return;
        if (ticksUntilCloseVzc >= 0) return;
        if (abilitySelectDelayTicks > 0) return;
        if (this.buttonPressDelayTicks > 0) return;

        ScreenCanceler.cancelFutureScreens(names.size(), ScreenCanceler.Type.VZC);
        for (String name : names) {
            client.player.networkHandler.sendChatCommand("vzc " + name);
            this.vzcQueue.remove(name);  // in case it was also queued
        }
        this.lastScreenSyncId += names.size();
        // have to send closescreens2cpacket after > 1 tick delay since
        // server defers commands to main thread instead of handling in network thread
        // so sending closescreens2cpacket instantly is too early
        ticksUntilCloseVzc = CLOSE_VZC_DELAY_TICKS;
    }

    static void sendPacket(Packet<?> packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() != null && client.getNetworkHandler().getConnection() != null) {
            client.getNetworkHandler().getConnection().send(packet);
        }
    }

    private boolean isLookingAtButton() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null) return false;
        if (!(client.crosshairTarget instanceof BlockHitResult lookingAt)) return false;
        Block block = client.world.getBlockState(lookingAt.getBlockPos()).getBlock();

        return block instanceof ButtonBlock;
    }

    private UpdateManager() {}
}
