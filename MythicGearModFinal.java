package com.mythicgear;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Mod(MythicGearMod.MODID)
public class MythicGearMod {
    public static final String MODID = "mythicgear";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final List<Supplier<? extends Item>> ALL_ITEMS = new ArrayList<>();

    public enum TierDef {
        EMBERITE("emberite", 2, 850, 7.0f, 2, 14),
        TIDEQUARTZ("tidequartz", 2, 950, 7.5f, 2, 16),
        STORMSTEEL("stormsteel", 3, 1300, 8.5f, 3, 18),
        VERDANTITE("verdantite", 3, 1400, 8.0f, 3, 20),
        VOIDSHARD("voidshard", 4, 1800, 9.0f, 3, 22),
        FROSTMYTHRIL("frostmythril", 4, 1950, 9.5f, 3, 24),
        SOLARITE("solarite", 4, 2100, 10.0f, 4, 25),
        UMBRALITE("umbralite", 5, 2400, 10.5f, 4, 26),
        CELESTITE("celestite", 5, 3000, 12.0f, 5, 30);

        public final String name;
        public final int level, dur, ench;
        public final float spd;

        TierDef(String name, int level, int dur, float spd, int ench) {
            this.name = name; this.level = level; this.dur = dur; this.spd = spd; this.ench = ench;
        }
    }

    public MythicGearMod(IEventBus bus) {
        for (TierDef t : TierDef.values()) {
            DeferredBlock<Block> ore = BLOCKS.register(t.name + "_ore", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> dsOre = BLOCKS.register(t.name + "_deepslate_ore", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5f, 3.0f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> rawBlock = BLOCKS.register(t.name + "_raw_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(5.0f, 6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> metalBlock = BLOCKS.register(t.name + "_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 8.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));

            ITEMS.registerSimpleBlockItem(ore);
            ITEMS.registerSimpleBlockItem(dsOre);
            ITEMS.registerSimpleBlockItem(rawBlock);
            ITEMS.registerSimpleBlockItem(metalBlock);

            DeferredItem<Item> raw = ITEMS.registerSimpleItem(t.name + "_raw");
            DeferredItem<Item> ingot = ITEMS.registerSimpleItem(t.name + "_ingot");
            ALL_ITEMS.add(raw);
            ALL_ITEMS.add(ingot);

            Tier tier = new SimpleTier(Tags.Blocks.NEEDS_NETHERITE_TOOL, t.dur, t.spd, 1.0f, t.ench, () -> Ingredient.of(ingot.get()));

            ALL_ITEMS.add(ITEMS.register(t.name + "_sword", () -> new SwordItem(tier, new Item.Properties().attributes(SwordItem.createAttributes(tier, 3, -2.4f)))));
            ALL_ITEMS.add(ITEMS.register(t.name + "_pickaxe", () -> new PickaxeItem(tier, new Item.Properties().attributes(PickaxeItem.createAttributes(tier, 1, -2.8f)))));
            ALL_ITEMS.add(ITEMS.register(t.name + "_axe", () -> new AxeItem(tier, new Item.Properties().attributes(AxeItem.createAttributes(tier, 6, -3.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name + "_shovel", () -> new ShovelItem(tier, new Item.Properties().attributes(ShovelItem.createAttributes(tier, 1.5f, -3.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name + "_hoe", () -> new HoeItem(tier, new Item.Properties().attributes(HoeItem.createAttributes(tier, -2, -1.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name + "_bow", () -> new BowItem(new Item.Properties().durability(t.dur))));
        }

        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mythicgear"))
            .icon(() -> new ItemStack(ALL_ITEMS.get(0).get()))
            .displayItems((params, out) -> {
                for (Supplier<? extends Item> i : ALL_ITEMS) out.accept(i.get());
                for (var b : BLOCKS.getEntries()) out.accept(b.get().asItem());
            }).build());

        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(new Events());
    }

    public static class Events {
        @SubscribeEvent
        public void onTick(LivingEvent.LivingTickEvent event) {
            LivingEntity e = event.getEntity();
            if (e.level().isClientSide || e.tickCount % 20 != 0) return;

            ItemStack main = e.getMainHandItem();
            ItemStack off = e.getOffhandItem();

            if (main.getItem() instanceof SwordItem || main.getItem() instanceof PickaxeItem || main.getItem() instanceof AxeItem || main.getItem() instanceof ShovelItem || main.getItem() instanceof HoeItem) {
                e.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 0, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, false));
            }
            if (off.getItem() instanceof SwordItem) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, false));
            }
        }
    }
}
