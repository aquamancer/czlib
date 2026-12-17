package com.aquamancer.czlib.api.abils;

import com.aquamancer.czlib.api.util.TextUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum Passives implements Ability<Passives>, HasAbilitySpec {
    ENLIGHTENMENT("Enlightenment", AbilitySpec.DAWN),
    REJUVENATION("Rejuvenation", AbilitySpec.DAWN),
    SUNDROPS("Sundrops", AbilitySpec.DAWN),

    BRAMBLE_SHELL("Bramble Shell", AbilitySpec.EARTH),
    BULWARK("Bulwark", AbilitySpec.EARTH),
    TOUGHNESS("Toughness", AbilitySpec.EARTH),

    DETONATION("Detonation", AbilitySpec.FLAME),
    PRIMORDIAL_MASTERY("Primordial Mastery", AbilitySpec.FLAME),
    PYROMANIA("Pyromania", AbilitySpec.FLAME),

    FROZEN_DOMAIN("Frozen Domain", AbilitySpec.FROST),
    ICEBREAKER("Icebreaker", AbilitySpec.FROST),

    BRUTALIZE("Brutalize", AbilitySpec.SHADOW),
    DEADLY_STRIKE("Deadly Strike", AbilitySpec.SHADOW),
    DETHRONER("Dethroner", AbilitySpec.SHADOW),
    SHADOW_SLAM("Shadow Slam", AbilitySpec.SHADOW),

    SHARPSHOOTER("Sharpshooter", AbilitySpec.STEEL),
    SPLIT_ARROW("Split Arrow", AbilitySpec.STEEL),

    AEROMANCY("Aeromancy", AbilitySpec.WIND),
    DODGING("Dodging", AbilitySpec.WIND),
    ONE_WITH_THE_WIND("One with the Wind", AbilitySpec.WIND),
    RESTORING_DRAFT("Restoring Draft", AbilitySpec.WIND),

    ABNORMALITY("Abnormality", AbilitySpec.PRISMATIC),
    GENEROSITY("Generosity", AbilitySpec.PRISMATIC),
    CHARITY("Charity", AbilitySpec.PRISMATIC),
    FLEXIBILITY("Flexibility", AbilitySpec.PRISMATIC),
    MULTIPLICITY("Multiplicity", AbilitySpec.PRISMATIC),
    PROSPERITY("Prosperity", AbilitySpec.PRISMATIC),
    REBIRTH("Rebirth", AbilitySpec.PRISMATIC),
    DIVERSITY("Diversity", AbilitySpec.PRISMATIC),
    OPPORTUNITY("Opportunity", AbilitySpec.PRISMATIC);

    private final String displayName;
    private final AbilitySpec spec;

    Passives(String displayName, AbilitySpec spec) {
        this.displayName = displayName;
        this.spec = spec;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public AbilitySpec getSpec() {
        return this.spec;
    }

    public int getColor() {
        return this.spec.getColor();
    }

    @Override
    public Passives getAbility() {
        return this;
    }

    @Override
    public MutableText getText() {
        return this.spec.applyColor(Text.literal(this.getDisplayName()));
    }

    private static final Map<String, Passives> fromString = Arrays.stream(values())
            .collect(Collectors.toMap(Passives::getDisplayName, Function.identity()));

    public static Optional<Passives> from(String string) {
        if (string == null) return Optional.empty();
        return Optional.ofNullable(fromString.get(string));
    }

    public static Optional<Passives> from(ItemStack item) {
        if (item == null) return Optional.empty();
        return from(item.getName().getString());
    }

    public static Optional<Passives> from(List<Text> tooltip) {
        if (tooltip.isEmpty()) return Optional.empty();
        return from(tooltip.get(0).getString());
    }

    public static Optional<AbilitySpec> getSpec(String string) {
        return from(string).map(Passives::getSpec);
    }
}
