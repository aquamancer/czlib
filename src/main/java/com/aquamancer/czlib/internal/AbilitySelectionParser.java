package com.aquamancer.czlib.internal;

import com.aquamancer.czlib.api.Party;
import com.aquamancer.czlib.api.PartyMember;
import com.aquamancer.czlib.api.ZenithApi;
import com.aquamancer.czlib.api.abils.*;
import com.aquamancer.czlib.api.abils.gifts.CallicarpasHat;
import com.aquamancer.czlib.api.abils.gifts.Gifts;
import com.aquamancer.czlib.api.screens.ZenithScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

@ApiStatus.Internal
public class AbilitySelectionParser {
    private static final Item EMPTY_SLOT = Registries.ITEM.get(new Identifier("minecraft", "light_gray_stained_glass_pane"));
    private static final int MIDDLE_ROW_START = 9;
    private static final int MIDDLE_ROW_END = 17;

    public static void onSlotClicked(int slot, ScreenHandler screenHandler, int button, SlotActionType slotActionType) {
        if (!ShardTracker.inZenithShard()) return;
        if (slot < MIDDLE_ROW_START || slot > MIDDLE_ROW_END) return;
        if (slot >= screenHandler.getStacks().size()) return;
        if (button != 0 || slotActionType != SlotActionType.PICKUP) return;
        ItemStack item = screenHandler.getSlot(slot).getStack();
        if (item.getItem() == EMPTY_SLOT || item.isEmpty()) return;
        Screen openedScreen = MinecraftClient.getInstance().currentScreen;
        if (openedScreen == null) return;
        String title = openedScreen.getTitle().getString();
        ZenithScreen screen = ZenithScreen.from(title).orElse(null);
        if (screen == null) return;

        String self = SelfIdentifier.getSelfName();
        Party party = ZenithApi.getInstance().getPartyManager();
        switch (screen) {
            case ABILITY, UPGRADE, GRIMOIRE_ABILITY, STATUE_OF_REGRET_ADD -> {
                Optional<Active> active = Active.from(item);
                if (active.isPresent()) {
                    party.addAbility(self, active.get());
                    return;
                }
                Optional<Passive> passive = Passive.from(item);
                if (passive.isPresent()) {
                    party.addAbility(self, passive.get());
                    return;
                }
                Optional<Curse> curse = Curse.from(item);
                if (curse.isPresent()) {
                    party.addAbility(self, curse.get());
                    return;
                }
                Optional<Gifts> gift = Gifts.from(item);
                if (gift.isPresent()) {
                    party.addGift(self, gift.get());
                    return;
                }
            }
            case GENEROSITY -> {
                PartyMember s = ZenithApi.getInstance().getSelf().orElse(null);
                Active active = Active.from(item).orElse(null);
                if (active != null) {
                    if (s != null) {
                        // accepting a gift has no effect if the slot is taken by a different active
                        PartyMember.BlockReason blockReason = s.isBlocked(active.getAbility(), false);
                        if (blockReason != PartyMember.BlockReason.NOT_BLOCKED && blockReason != PartyMember.BlockReason.ALREADY_HAS) return;
                        // accepting a gift of the same active has no effect if the existing is equal or higher rarity
                        Active existing = s.getActive(active.getAbility()).orElse(null);
                        if (existing != null && existing.getRarity().compareTo(active.getRarity()) >= 0) return;
                    }
                    party.addAbility(self, active);
                    return;
                }
                Passive passive = Passive.from(item).orElse(null);
                if (passive != null) {
                    if (s != null) {
                        Passive existing = s.getPassive(passive.getAbility()).orElse(null);
                        if (existing != null && existing.getRarity().compareTo(passive.getRarity()) >= 0) return;
                    }
                    party.addAbility(self, passive);
                    return;
                }
                Gifts gift = Gifts.from(item).orElse(null);
                if (gift != null) {
                    if (s != null && s.getGift(gift).isPresent()) return;
                    party.addGift(self, gift);
                    return;
                }
            }
            case ASPECT -> {
                Optional<Aspect> aspect = Aspect.from(item);
                aspect.ifPresent(value -> party.setAspect(self, value));
            }
            case QUILL_REMOVE -> {
                Optional<Spec> removed = Spec.from(item);
                removed.ifPresent(spec -> party.loseSpec(self, spec));
            }
            case QUILL_REPLACE -> {
                Optional<Spec> gained = Spec.from(item);
                gained.ifPresent(spec -> party.addSpec(self, spec));
            }
            case POINTED_HAT -> {
                Optional<Spec> tree = Spec.from(item);
                tree.ifPresent(spec -> party.addGift(self, new CallicarpasHat(spec.toAbilitySpec())));
            }
            case CLAIM_LEGACY_ABILITY -> {
                Active active = Active.from(item).orElse(null);
                if (active == null) return;
                PartyMember s = ZenithApi.getInstance().getSelf().orElse(null);
                if (s != null) {
                    // replaces existing ability if slot is occupied
                    s.getActives().keySet().stream()
                            .filter(a -> a.getSlot() == active.getSlot())
                            .forEach(a -> party.loseAbility(self, a));
                }

                party.addAbility(self, active);
            }
        }
    }
}
