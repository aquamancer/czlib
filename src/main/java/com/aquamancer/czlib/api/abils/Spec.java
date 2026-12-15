package com.aquamancer.czlib.api.abils;

import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum Spec {
    DAWN("Dawnbringer", 0xf0b326),
    EARTH("Earthbound", 0x6b3d2d),
    FLAME("Flamecaller", 0xf04e21),
    FROST("Frostborn", 0xa3cbe1),
    SHADOW("Shadowdancer", 0x7948af),
    STEEL("Steelsage", 0x929292),
    WIND("Windwalker", 0xc0dea9);

    private final String name;
    private final int color;

    Spec(String name, int color) {
        this.name = name;
        this.color = color;
    }

    public String getDisplayName() {
        return this.name;
    }

    public AbilitySpec toAbilitySpec() {
        return AbilitySpec.from(this);
    }

    public int getColor() {
        return this.color;
    }

    public MutableText applyColor(MutableText text) {
        return toAbilitySpec().applyColor(text);
    }

    public MutableText getText() {
        return applyColor(Text.literal(this.getDisplayName()));
    }

    private static final Map<String, Spec> fromString = Arrays.stream(values())
            .collect(Collectors.toMap(Spec::getDisplayName, Function.identity()));

    public static Optional<Spec> from(String string) {
        if (string == null) return Optional.empty();
        return Optional.ofNullable(fromString.get(string));
    }

    public static Optional<Spec> from(ItemStack item) {
        if (item == null) return Optional.empty();
        return from(item.getName().getString());
    }

    public static EnumSet<Spec> getComplement(Collection<Spec> collection) {
        if (collection == null || collection.isEmpty()) {
            return EnumSet.allOf(Spec.class);
        }
        return EnumSet.complementOf(EnumSet.copyOf(collection));
    }

    public static class SpecComparator implements Comparator<Spec> {
        private final Map<Spec, Integer> priority;
        public SpecComparator(Map<Spec, Integer> priority) {
            this.priority = priority;
        }

        @Override
        public int compare(Spec o1, Spec o2) {
            Integer p1 = priority.get(o1);
            Integer p2 = priority.get(o2);
            if (p1 == null && p2 == null) return 0;
            if (p1 == null) return -1;
            if (p2 == null) return 1;
            return Integer.compare(p1, p2);
        }

        public static SpecComparator fromAbilitySpec(Map<AbilitySpec, Integer> priority) {
            Map<Spec, Integer> convertedMap = new EnumMap<>(Spec.class);
            priority.forEach((abilitySpec, value) -> {
                Optional<Spec> converted = abilitySpec.toSpec();
                if (converted.isPresent()) {
                    convertedMap.put(converted.get(), value);
                }
            });
            return new SpecComparator(convertedMap);
        }
    }
}
