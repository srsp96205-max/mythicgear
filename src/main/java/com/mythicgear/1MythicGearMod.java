package com.mythicgear;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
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

    // Упрощённый enum — без лишних полей, чтобы не путаться с конструктором
    public enum TierDef {
        EMBERITE("emberite", 2, 850, 7.0f, 2, 14, new int[]{2,6,5,2}, 0.0f, 0.0f, 0),
        TIDEQUARTZ("tidequartz", 2, 950, 7.5f, 2, 16, new int[]{2,6,6,2}, 0.0f, 0.0f, 1),
        STORMSTEEL("stormsteel", 3, 1300, 8.5f, 3, 18, new int[]{3,7,6,3}, 0.5f, 0.0f, 2),
        VERDANTITE("verdantite", 3, 1400, 8.0f, 3, 20, new int[]{3,7,6,3}, 0.5f, 0.0f, 3),
        VOIDSHARD("voidshard", 4, 1800, 9.0f, 3, 22, new int[]{3,8,7,3}, 1.0f, 0.0f, 4),
        FROSTMYTHRIL("frostmythril", 4, 1950, 9.5f, 3, 24, new int[]{3,8,7,3}, 1.5f, 0.05f, 5),
        SOLARITE("solarite", 4, 2100, 10.0f, 4, 25, new int[]{4,9,7,4}, 1.5f, 0.05f, 6),
        UMBRALITE("umbralite", 5, 2400, 10.5f, 4, 26, new int[]{4,9,8,4}, 2.0f, 0.10f, 7),
        CELESTITE("celestite", 5, 3000, 12.0f, 5, 30, new int[]{4,10,9,4}, 2.5f, 0.15f, 8);

        public final String name; public final int dur, ench, effect;
        public final float spd, tough, kb; public final int[] armor;
        TierDef(String name, int level, int dur, float spd, int ench, int[] armor, float tough, float kb, int effect) {
            this.name=name; this.dur=dur; this.spd=spd; this.ench=ench;
            this.armor=armor; this.tough=tough; this.kb=kb; this.effect=effect;
        }
    }

    // Paxel: исправленный конструктор под 1.21.1
    public static class PaxelItem extends DiggerItem {
        public PaxelItem(Tier tier, float dmg, float spd, Properties props) {
            super(tier, dmg, spd, props);
        }
        @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE)
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL) || super.isCorrectToolForDrops(stack, state);
        }
        @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE)
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return this.getTier().getSpeed();
            return super.getDestroySpeed(stack, state);
        }
    }

    public static class MythicBow extends BowItem {
        public final int effect;
        public MythicBow(Properties p, int e) { super(p); this.effect=e; }
        @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
            if (entity instanceof Player player) {
                int i = this.getUseDuration(stack, player) - timeLeft;
                float f = getPowerForTime(i);
                if (f < 0.1F) return;
                if (!level.isClientSide) {
                    Arrow arrow = new Arrow(level, player, stack, null);
                    arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f*3.0F, 1.0F);
                    arrow.setBaseDamage(arrow.getBaseDamage()*1.4D + 1.0D);
                    arrow.getPersistentData().putInt("MythicTier", this.effect);
                    level.addFreshEntity(arrow);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.awardStat(Stats.ITEM_USED.get(this));
                if (!player.getAbilities().instabuild) stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
        }
    }

    public MythicGearMod(IEventBus bus) {
        for (TierDef t : TierDef.values()) {
            DeferredBlock<Block> ore = BLOCKS.register(t.name+"_ore", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f,3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> dsOre = BLOCKS.register(t.name+"_deepslate_ore", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5f,3.0f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> rawBlock = BLOCKS.register(t.name+"_raw_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(5.0f,6.0f).sound(SoundType.STONE).requiresCorrectToolForDrops()));
            DeferredBlock<Block> metalBlock = BLOCKS.register(t.name+"_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f,8.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
            ITEMS.registerSimpleBlockItem(ore); ITEMS.registerSimpleBlockItem(dsOre);
            ITEMS.registerSimpleBlockItem(rawBlock); ITEMS.registerSimpleBlockItem(metalBlock);

            DeferredItem<Item> raw = ITEMS.registerSimpleItem(t.name+"_raw");
            DeferredItem<Item> ingot = ITEMS.registerSimpleItem(t.name+"_ingot");
            ALL_ITEMS.add(raw); ALL_ITEMS.add(ingot);

            // SimpleTier под 1.21.1: (tag, durability, speed, attackDamage, enchant, repairIngredient)
            Tier tier = new SimpleTier(Tags.Blocks.NEEDS_NETHERITE_TOOL, t.dur, t.spd, 1.0f, t.ench, () -> Ingredient.of(ingot.get()));

            ALL_ITEMS.add(ITEMS.register(t.name+"_sword", () -> new SwordItem(tier, new Item.Properties().attributes(SwordItem.createAttributes(tier, 3, -2.4f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_pickaxe", () -> new PickaxeItem(tier, new Item.Properties().attributes(PickaxeItem.createAttributes(tier, 1, -2.8f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_axe", () -> new AxeItem(tier, new Item.Properties().attributes(AxeItem.createAttributes(tier, 6, -3.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_shovel", () -> new ShovelItem(tier, new Item.Properties().attributes(ShovelItem.createAttributes(tier, 1.5f, -3.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_hoe", () -> new HoeItem(tier, new Item.Properties().attributes(HoeItem.createAttributes(tier, -2, -1.0f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_paxel", () -> new PaxelItem(tier, 2.0f, -2.6f, new Item.Properties().attributes(DiggerItem.createAttributes(tier, 2.0f, -2.6f)))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_bow", () -> new MythicBow(new Item.Properties().durability(t.dur), t.effect)));
            ALL_ITEMS.add(ITEMS.register(t.name+"_shield", () -> new ShieldItem(new Item.Properties().durability(1200 + t.dur/2))));

            // Броня под 1.21.1: через humanoidArmor, без кастомного ArmorMaterial
            ALL_ITEMS.add(ITEMS.register(t.name+"_helmet", () -> new Item(new Item.Properties().humanoidArmor(
                Holder.direct(new ArmorMaterial(
                    t.dur / 11,
                    new java.util.EnumMap<>(ArmorItem.Type.class) {{ put(ArmorItem.Type.HELMET, t.armor[3]); }},
                    t.ench, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), () -> Ingredient.of(ingot.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, t.name))),
                    t.tough, t.kb
                )), ArmorItem.Type.HELMET
            ))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_chestplate", () -> new Item(new Item.Properties().humanoidArmor(
                Holder.direct(new ArmorMaterial(
                    t.dur / 16,
                    new java.util.EnumMap<>(ArmorItem.Type.class) {{ put(ArmorItem.Type.CHESTPLATE, t.armor[2]); }},
                    t.ench, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), () -> Ingredient.of(ingot.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, t.name))),
                    t.tough, t.kb
                )), ArmorItem.Type.CHESTPLATE
            ))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_leggings", () -> new Item(new Item.Properties().humanoidArmor(
                Holder.direct(new ArmorMaterial(
                    t.dur / 15,
                    new java.util.EnumMap<>(ArmorItem.Type.class) {{ put(ArmorItem.Type.LEGGINGS, t.armor[1]); }},
                    t.ench, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), () -> Ingredient.of(ingot.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, t.name))),
                    t.tough, t.kb
                )), ArmorItem.Type.LEGGINGS
            ))));
            ALL_ITEMS.add(ITEMS.register(t.name+"_boots", () -> new Item(new Item.Properties().humanoidArmor(
                Holder.direct(new ArmorMaterial(
                    t.dur / 13,
                    new java.util.EnumMap<>(ArmorItem.Type.class) {{ put(ArmorItem.Type.BOOTS, t.armor[0]); }},
                    t.ench, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), () -> Ingredient.of(ingot.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, t.name))),
                    t.tough, t.kb
                )), ArmorItem.Type.BOOTS
            ))));
        }

        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mythicgear"))
            .icon(() -> new ItemStack(ALL_ITEMS.get(0).get()))
            .displayItems((params, out) -> {
                for (Supplier<? extends Item> i : ALL_ITEMS) out.accept(i.get());
                for (var b : BLOCKS.getEntries()) out.accept(b.get().asItem());
            }).build());

        BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(new Events());
    }

    public static class Events {
        @SubscribeEvent
        public void onArrowImpact(ProjectileImpactEvent event) {
            if (event.getProjectile() instanceof AbstractArrow arrow) {
                int tier = arrow.getPersistentData().getInt("MythicTier");
                if (tier <= 0 || !(arrow.level() instanceof ServerLevel sl)) return;
                switch (tier) {
                    case 0 -> arrow.setRemainingFireTicks(160);
                    case 1 -> { for (LivingEntity e : arrow.level().getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(3.0))) if (e != arrow.getOwner()) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2)); }
                    case 2 -> { LightningBolt b = EntityType.LIGHTNING_BOLT.create(sl); if (b != null) { b.moveTo(arrow.position()); sl.addFreshEntity(b); } }
                    case 6 -> sl.explode(null, arrow.getX(), arrow.getY(), arrow.getZ(), 2.5f, false, Level.ExplosionInteraction.NONE);
                    case 8 -> sl.explode(null, arrow.getX(), arrow.getY(), arrow.getZ(), 3.5f, false, Level.ExplosionInteraction.NONE);
                }
            }
        }
        @SubscribeEvent
        public void onTick(LivingEvent.LivingTickEvent event) {
            LivingEntity e = event.getEntity();
            if (e.level().isClientSide || e.tickCount % 40 != 0) return;
            ItemStack[] armor = {e.getItemBySlot(EquipmentSlot.HEAD), e.getItemBySlot(EquipmentSlot.CHEST), e.getItemBySlot(EquipmentSlot.LEGS), e.getItemBySlot(EquipmentSlot.FEET)};
            int cnt = 0, sum = 0;
            for (ItemStack s : armor) {
                if (s.getItem() instanceof ArmorItem ai) {
                    cnt++;
                    String mat = ai.getMaterial().value().layers().get(0).getAssetName();
                    for (TierDef td : TierDef.values()) if (td.name.equals(mat)) sum += td.ordinal();
                }
            }
            if (cnt == 4) {
                int avg = sum/4;
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, Math.min(avg/3, 2), false, false));
                if (avg >= 6) e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false));
                if (avg >= 8) e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false));
            }
        }
    }
}
