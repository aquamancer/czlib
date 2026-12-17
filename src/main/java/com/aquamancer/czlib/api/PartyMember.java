package com.aquamancer.czlib.api;

import com.aquamancer.czlib.api.abils.*;
import com.aquamancer.czlib.api.abils.gifts.Gift;
import com.aquamancer.czlib.api.abils.gifts.Gifts;
import com.aquamancer.czlib.api.abils.gifts.TreasureMap;
import com.aquamancer.czlib.api.event.ZenithApiUpdateEvents;
import com.aquamancer.czlib.api.rooms.Room;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PartyMember {
    private AbstractClientPlayerEntity entity;

    private final String name;
    private double graveTimer;

    private EnumSet<Spec> specs = EnumSet.noneOf(Spec.class);
    private EnumMap<Passives, Passive> passives = new EnumMap<>(Passives.class);
    private EnumSet<Curse> curses = EnumSet.noneOf(Curse.class);
    private Aspect aspect;
    private EnumMap<Actives, Active> actives = new EnumMap<>(Actives.class);
    private EnumMap<Gifts, Gift> gifts = new EnumMap<>(Gifts.class);
    private EnumMap<Spec, Integer> charmLines = new EnumMap<>(Spec.class);

    public PartyMember(String name) {
        this.name = name;
    }

    void onRoomSpawned(Room room, boolean isWildcard) {
        Gift wildcard = gifts.get(Gifts.WILD_CARD);
        if (wildcard != null && isWildcard) {
            wildcard.increment();
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }

        if (gifts.get(Gifts.TREASURE_MAP) instanceof TreasureMap map) {
            if (map.onRoomSpawned(room, isWildcard)) {
                if (map.getCounter() <= 0) {
                    gifts.remove(Gifts.TREASURE_MAP);
                }
                ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
            }
        }
    }

    void onRoomReward(Room room, boolean isWildcard) {
        Gift northernStar = gifts.get(Gifts.NORTHERN_STAR);
        if (northernStar != null && (room == Room.ABILITY_ELITE || room == Room.UPGRADE_ELITE)) {
            northernStar.decrement();
            if (northernStar.getCounter() <= 0) {
                gifts.remove(Gifts.NORTHERN_STAR);
            }
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }

        Gift hat = gifts.get(Gifts.CALLICARPAS_POINTED_HAT);
        if (hat != null && (room == Room.ABILITY || room == Room.ABILITY_ELITE)) {
            hat.decrement();
            if (hat.getCounter() <= 0) {
                gifts.remove(Gifts.CALLICARPAS_POINTED_HAT);
            }
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }

        Gift pendant = this.gifts.get(Gifts.AVARICIOUS_PENDANT);
        if (pendant != null && (room == Room.ABILITY_ELITE || room == Room.UPGRADE_ELITE)) {
            pendant.increment();
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void onFloorCleared() {
        if (this.gifts.remove(Gifts.BROKEN_CLOCK) != null) {
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }

        Gift pendant = this.gifts.get(Gifts.AVARICIOUS_PENDANT);
        if (pendant != null) {
            pendant.increment();
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void onSentToLootroom(boolean beatZenith) {
        Gift pendant = this.gifts.get(Gifts.AVARICIOUS_PENDANT);
        if (pendant != null && !beatZenith) {
            pendant.increment();
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void onDeath() {
        if (gifts.remove(Gifts.CRACKED_IDOL) != null) {
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void setEntity(AbstractClientPlayerEntity entity) {
        this.entity = entity;
    }

    void setGraveTimer(double time) {
        double old = this.graveTimer;
        this.graveTimer = time;

        if (this.graveTimer != old) {
            ZenithApiUpdateEvents.GRAVE_TIMER.invoker().onUpdate(this);
        }
    }

    void setPassives(Set<Passive> passives) {
        EnumMap<Passives, Passive> newPassives = new EnumMap<>(Passives.class);
        passives.forEach(p -> newPassives.put(p.getAbility(), p));

        EnumMap<Passives, Passive> oldPassives = this.passives;
        this.passives = newPassives;

        boolean changed = this.passives.size() != oldPassives.size()
                || this.passives.entrySet().stream().anyMatch((entry) -> {
                    Passive other = oldPassives.get(entry.getKey());
                    return other == null || !entry.getValue().deepEquals(other);
                });
        if (changed) {
            ZenithApiUpdateEvents.PASSIVE.invoker().onUpdate(this);
        }
    }

    void setCurses(EnumSet<Curse> curses) {
        EnumSet<Curse> old = this.curses;
        this.curses = curses;

        if (!this.curses.equals(old)) {
            ZenithApiUpdateEvents.CURSE.invoker().onUpdate(this);
        }
    }

    void setGifts(Set<Gifts> gifts) {
        if (this.gifts.keySet().retainAll(gifts)) {
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void setSpecs(EnumSet<Spec> specs) {
        EnumSet<Spec> old = this.specs;
        this.specs = specs;

        if (!this.specs.equals(old)) {
            ZenithApiUpdateEvents.SPEC.invoker().onUpdate(this);
        }
    }

    void setAspect(Aspect aspect) {
        Aspect old = this.aspect;
        this.aspect = aspect;

        if (this.aspect != old) {
            ZenithApiUpdateEvents.ASPECT.invoker().onUpdate(this);
        }
    }

    void setActives(Set<Active> actives) {
        EnumMap<Actives, Active> newActives = new EnumMap<>(Actives.class);
        actives.forEach(a -> newActives.put(a.getAbility(), a));

        EnumMap<Actives, Active> oldActives = this.actives;
        this.actives = newActives;

        boolean changed = this.actives.size() != oldActives.size()
                || this.actives.entrySet().stream().anyMatch((entry) -> {
                    Active other = oldActives.get(entry.getKey());
                    return other == null || !entry.getValue().deepEquals(other);
                });
        if (changed) {
            ZenithApiUpdateEvents.ACTIVE.invoker().onUpdate(this);
        }
    }

    void addAbility(Passive passive) {
        Passive old = this.passives.put(passive.getAbility(), passive);

        if (old == null || !old.deepEquals(passive)) {
            ZenithApiUpdateEvents.PASSIVE.invoker().onUpdate(this);
        }
    }

    void addAbility(Curse curse) {
        if (this.curses.add(curse)) {
            ZenithApiUpdateEvents.CURSE.invoker().onUpdate(this);
            if (curse == Curse.ENVY) {
                this.invertSpecs();
            }
        }
    }

    void addAbility(Active active) {
        Active replaced = this.actives.put(active.getAbility(), active);
        if (replaced == null || !replaced.deepEquals(active)) {
            ZenithApiUpdateEvents.ACTIVE.invoker().onUpdate(this);
        }
    }

    void loseAbility(Passives passive) {
        Passive old = this.passives.remove(passive);
        if (old != null) {
            ZenithApiUpdateEvents.PASSIVE.invoker().onUpdate(this);
        }
    }

    void loseAbility(Curse curse) {
        if (this.curses.remove(curse)) {
            ZenithApiUpdateEvents.CURSE.invoker().onUpdate(this);
        }
    }

    void loseAbility(Actives active) {
        if (this.actives.remove(active) != null) {
            ZenithApiUpdateEvents.ACTIVE.invoker().onUpdate(this);
        }
    }

    void loseAbility(Gifts gift) {
        if (this.gifts.remove(gift) != null) {
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        }
    }

    void addSpec(Spec spec) {
        if (this.specs.add(spec)) {
            ZenithApiUpdateEvents.SPEC.invoker().onUpdate(this);
        }
    }

    void loseSpec(Spec spec) {
        if (this.specs.remove(spec)) {
            ZenithApiUpdateEvents.SPEC.invoker().onUpdate(this);
        }
    }

    void invertSpecs() {
        this.specs = this.getInvertedSpecs();

        if (!this.specs.equals(EnumSet.allOf(Spec.class))) {
            ZenithApiUpdateEvents.SPEC.invoker().onUpdate(this);
        }
    }

    private void replaceAll(Function<Active, Active> newActive, Function<Passive, Passive> newPassive) {
        this.setActives(new HashSet<>(this.actives.values().stream().map(newActive).toList()));
        this.setPassives(new HashSet<>(this.passives.values().stream().map(newPassive).toList()));
    }

    private void replaceAll(Function<Rarity, Rarity> newRarity) {
        this.replaceAll(
                (old) -> new Active(old.getAbility(), old.getSpec(), newRarity.apply(old.getRarity())),
                (old) -> new Passive(old.getAbility(), old.getSpec(), newRarity.apply(old.getRarity()))
        );
    }

    void downgradeAll() {
        this.replaceAll(Rarity::downgrade);
    }

    void megaHammer() {
        this.replaceAll(Rarity::megahammer);
    }

    void upgradeBy2() {
        this.replaceAll(Rarity::upgradeBy2);
    }

    void addGift(Gifts gift) {
        if (gift.isPersistent()) {
            if (gift == Gifts.TREASURE_MAP) {
                this.gifts.put(Gifts.TREASURE_MAP, new TreasureMap());
            } else {
                this.gifts.put(gift, new Gift(gift));
            }
            ZenithApiUpdateEvents.GIFT.invoker().onUpdate(this);
        } else {
            switch (gift) {
                case MEGA_HAMMER -> this.megaHammer();
                case KALEIDOSCOPIC_LENS -> this.invertSpecs();
                case VENOM_OF_THE_BROODMOTHER -> { /* todo need ascension value to determine the effect */ }
                // all other gifts are handled by chat messages or gui screens
            }
        }
    }

    void addGift(Gift gift) {
        this.gifts.put(gift.getAbility(), gift);
    }

    void setCharmLines(EnumMap<Spec, Integer> charmLines) {
        EnumMap<Spec, Integer> old = this.charmLines;
        this.charmLines = charmLines;

        boolean changed = this.charmLines.size() != old.size()
                || this.charmLines.entrySet().stream().anyMatch((entry) -> {
                    Integer other = old.get(entry.getKey());
                    return !entry.getValue().equals(other);
                });
        if (changed) {
            ZenithApiUpdateEvents.VZC.invoker().onUpdate(this);
        }
    }

    public Optional<PlayerEntity> getEntity() {
        return Optional.ofNullable(this.entity);
    }

    public String getName() {
        return name;
    }

    public double getGraveTimer() {
        return graveTimer;
    }

    /** Returns a new Set */
    public EnumSet<Spec> getSpecs() {
        return specs.clone();
    }

    public EnumSet<Spec> getInvertedSpecs() {
        return Spec.getComplement(this.specs);
    }

    public boolean hasSpec(Spec spec) {
        return specs.contains(spec);
    }

    public Optional<Aspect> getAspect() {
        return Optional.ofNullable(aspect);
    }

    /** Returns a new Set */
    public EnumSet<Curse> getCurses() {
        return curses.clone();
    }

    /** Returns a reference */
    public Optional<Passive> getPassive(Passives passive) {
        return Optional.ofNullable(passives.get(passive));
    }

    /** Returns an unmodifiable view */
    public Map<Passives, Passive> getPassives() {
        return Collections.unmodifiableMap(passives);
    }

    /** Returns a new Map */
    public Map<Passives, Passive> getPassives(AbilitySpec spec) {
        return this.passives.entrySet().stream()
                .filter(e -> e.getKey().getSpec() == spec)
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a,
                        () -> new EnumMap<>(Passives.class)
                ));
    }

    /** Returns a new Set */
    public EnumSet<Passives> getPassiveSet(AbilitySpec spec) {
        // cannot use EnumSet.copyOf since it requires at least 1 element
        EnumSet<Passives> result = EnumSet.noneOf(Passives.class);
        result.addAll(this.passives.keySet().stream().filter(p -> p.getSpec() == spec).toList());
        return result;
    }

    public long getPassiveCount(AbilitySpec spec) {
        return this.passives.keySet().stream().filter(p -> p.getSpec() == spec).count();
    }

    /** Returns a reference */
    public Optional<Active> getActive(Actives active) {
        return Optional.ofNullable(actives.get(active));
    }

    /** Returns an unmodifiable view */
    public Map<Actives, Active> getActives() {
        return Collections.unmodifiableMap(actives);
    }

    /** Returns a new Map */
    public Map<Actives, Active> getActives(AbilitySpec spec) {
        return this.actives.entrySet().stream()
                .filter(e -> e.getKey().getSpec() == spec)
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a,
                        () -> new EnumMap<>(Actives.class)
                ));
    }

    /** Returns a new Map */
    public Map<Actives, Active> getActives(ActiveSlot slot) {
        return this.actives.entrySet().stream()
                .filter(e -> e.getKey().getSlot() == slot)
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a,
                        () -> new EnumMap<>(Actives.class)
                ));
    }

    /** Returns a new Set */
    public EnumSet<Actives> getActiveSet(AbilitySpec spec) {
        // cannot use EnumSet.copyOf since it requires at least 1 element
        EnumSet<Actives> result = EnumSet.noneOf(Actives.class);
        result.addAll(this.actives.keySet().stream().filter(a -> a.getSpec() == spec).toList());
        return result;
    }

    public long getActiveCount(AbilitySpec spec) {
        return this.actives.keySet().stream().filter(a -> a.getSpec() == spec).count();
    }

    public long getAbilityCount(AbilitySpec spec) {
        return this.getActiveCount(spec) + this.getPassiveCount(spec);
    }

    public Map<AbilitySpec, Long> getAbilityCounts() {
        Map<AbilitySpec, Long> result = new EnumMap<>(AbilitySpec.class);
        for (AbilitySpec spec : AbilitySpec.values()) {
            result.put(spec, getAbilityCount(spec));
        }
        return result;
    }

    /** Returns a reference */
    public Optional<Gift> getGift(Gifts gift) {
        return Optional.ofNullable(gifts.get(gift));
    }

    /** Returns an unmodifiable view */
    public Map<Gifts, Gift> getGifts() {
        return Collections.unmodifiableMap(gifts);
    }

    public boolean hasAbility(Ability<?> a) {
        Enum<?> ability = a.getAbility();
        if (ability instanceof Aspect) return this.aspect == ability;
        if (ability instanceof Curse) return this.curses.contains(ability);
        if (ability instanceof Gifts) return this.gifts.containsKey(ability);
        if (ability instanceof Actives) return this.actives.containsKey(ability);
        if (ability instanceof Passives) return this.passives.containsKey(ability);
        return false;
    }

    public boolean isSelf() {
        return ZenithApi.getInstance().isSelf(this);
    }

    /** Returns an unmodifiable view */
    public Map<Spec, Integer> getCharmLines() {
        return Collections.unmodifiableMap(charmLines);
    }

    public Optional<Spec> getCharmedSpec() {
        return charmLines.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }

    public boolean slotTaken(ActiveSlot slot) {
        if (slot == ActiveSlot.SWAP && this.curses.contains(Curse.ANCHORING)) {
            return true;
        }
        if (slot == ActiveSlot.WILDCARD) {
            Active convergence = this.actives.get(Actives.CONVERGENCE);
            int allowedWildcards = (convergence == null) ? 1 : Actives.getConvergenceValues(convergence.getRarity());
            long numWildcards = this.actives.keySet().stream().filter(a -> a.getSlot() == ActiveSlot.WILDCARD && a != Actives.CONVERGENCE).count();
            return numWildcards >= allowedWildcards;
        } else {
            return this.actives.keySet().stream().anyMatch(a -> a.getSlot() == slot);
        }
    }

    public enum BlockReason { NOT_BLOCKED, MORE_THAN_4, SLOT_TAKEN, ALREADY_HAS }
    public BlockReason isBlocked(Actives active, boolean limit4PerSpec) {
        if (this.actives.containsKey(active)) {
            return BlockReason.ALREADY_HAS;
        }
        if (this.slotTaken(active.getSlot()) && active != Actives.CONVERGENCE) {
            return BlockReason.SLOT_TAKEN;
        }
        if (limit4PerSpec && this.getActiveCount(active.getSpec()) >= 4) {
            return BlockReason.MORE_THAN_4;
        }
        return BlockReason.NOT_BLOCKED;
    }

    public long getGreedAmount() {
        return 5 * (this.actives.values().stream().filter(a -> a.getRarity().getLevel() >= Rarity.LEGENDARY.getLevel()).count()
                + this.passives.values().stream().filter(p -> p.getRarity().getLevel() >= Rarity.LEGENDARY.getLevel()).count());
    }

    public long getPrideAmount() {
        long count = 0;
        for (AbilitySpec spec : AbilitySpec.values()) {
            if (!spec.isPrideEligible()) continue;
            long abilityCount = getAbilityCount(spec);
            if (abilityCount > 4) {
                count += abilityCount;
            }
        }
        return count * 7;
    }

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder();
        s.append("Name=").append(name).append(", Grave=").append(graveTimer).append("s").append("\n");
        s.append("Specs=").append(specs).append("\n");
        s.append("Aspect=").append(aspect).append("\n");
        s.append("Curses=").append(curses).append("\n");
        s.append("Passives=").append(passives).append("\n");
        s.append("Actives=");
        if (actives != null) {
            s.append("{");
            for (Map.Entry<Actives, Active> e : actives.entrySet()) {
                s.append("\n    ").append(e.getKey()).append("={").append(e.getValue()).append("}");
            }
            s.append("\n}\n");
        } else {
            s.append("null\n");
        }
        s.append("\n").append("Charm lines=").append(charmLines);

        return s.toString();
    }
}