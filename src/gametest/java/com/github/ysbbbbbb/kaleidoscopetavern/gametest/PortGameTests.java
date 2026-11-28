package com.github.ysbbbbbb.kaleidoscopetavern.gametest;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.TapBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.PotionBottleBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.mixology.ShakerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.container.SimpleInput;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.DrinkEffectResolver;
import com.github.ysbbbbbb.kaleidoscopetavern.init.*;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.CocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.ShakerItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.SignatureCocktailBlockItem;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Comparator;
import java.util.UUID;
import java.util.function.Consumer;

import static com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.TapBlockEntity.TAKE_DRINK_TICKS;

/**
 * Development-only server regression tests; this source set is excluded from published jars.
 */
@EventBusSubscriber(modid = KaleidoscopeTavern.MOD_ID)
public final class PortGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("content_and_blockstates", PortGameTests::content),
            Map.entry("shaker_and_component_roundtrip", PortGameTests::shaker),
            Map.entry("cocktail_drinking_sound", PortGameTests::cocktailDrinkingSound),
            Map.entry("string_lights_equipment", BehaviorGameTests::stringLightsEquipment),
            Map.entry("pressing_tub_capabilities", BehaviorGameTests::pressingTubCapabilities),
            Map.entry("drink_containers", BehaviorGameTests::drinkContainers),
            Map.entry("ingredient_return_overflow", BehaviorGameTests::ingredientReturnOverflow),
            Map.entry("fuel_and_composting", BehaviorGameTests::fuelAndComposting),
            Map.entry("network_roundtrips", NetworkGameTests::roundTrips),
            Map.entry("shaker_timing", BehaviorGameTests::shakerTiming),
            Map.entry("effect_attributes", BehaviorGameTests::effectAttributes),
            Map.entry("bottle_interaction", BehaviorGameTests::bottleInteraction),
            Map.entry("public_names_and_aliases", NamespaceGameTests::publicNames),
            Map.entry("barrel_item_carrier", h -> barrel(h, false)),
            Map.entry("barrel_placed_carrier", h -> barrel(h, true)),
            Map.entry("barrel_ingredient_and_buckets", PortGameTests::barrelIngredientAndBuckets),
            Map.entry("barrel_unstackable_result", PortGameTests::barrelUnstackableResult));

    @SubscribeEvent
    public static void registerFunctions(net.neoforged.neoforge.registries.RegisterEvent event) {
        if (!Boolean.getBoolean("kaleidoscope_tavern.port_tests")) return;
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach((name, fn) -> helper.register(id(name), fn)));
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        if (!Boolean.getBoolean("kaleidoscope_tavern.port_tests")) return;
        var environment = event.registerEnvironment(id("port_tests"));
        TESTS.forEach((name, fn) -> {
            int timeout = switch (name) {
                case "barrel_unstackable_result" -> 120;
                case "barrel_placed_carrier" -> 50;
                default -> 40;
            };
            event.registerTest(id(name), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                    new TestData<>(environment, id("port_test"), timeout, 0, true)));
        });
    }

    private static Identifier id(String path) {
        return KaleidoscopeTavern.modLoc(path);
    }

    private static long count(Registry<?> registry) {
        return registry.keySet().stream().filter(id -> id.getNamespace().equals(KaleidoscopeTavern.MOD_ID)).count();
    }

    private static void content(GameTestHelper h) {
        h.assertValueEqual(count(BuiltInRegistries.BLOCK), 159L, "block count");
        h.assertValueEqual(count(BuiltInRegistries.ITEM), 157L, "item count");
        h.assertValueEqual(count(BuiltInRegistries.MOB_EFFECT), 12L, "effect count");
        h.assertValueEqual(h.getLevel().registryAccess().lookupOrThrow(ModDatapackRegistries.DRINK_EFFECT).listElements().count(), 37L, "drink effect definitions");
        for (var entry : ModBlocks.BLOCKS.getEntries()) {
            Block block = entry.get();
            String resource = "assets/kaleidoscope_tavern/blockstates/" + entry.getId().getPath() + ".json";
            try (var input = PortGameTests.class.getClassLoader().getResourceAsStream(resource)) {
                h.assertTrue(input != null, "Missing blockstate: " + resource);
                var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
                if (json.has("variants")) {
                    for (String variant : json.getAsJsonObject("variants").keySet()) {
                        if (variant.isEmpty()) continue;
                        for (String condition : variant.split(",")) {
                            String[] pair = condition.split("=");
                            var property = block.getStateDefinition().getProperty(pair[0]);
                            h.assertTrue(property != null, entry.getId() + " has no property " + pair[0]);
                            h.assertTrue(property.getValue(pair[1]).isPresent(), entry.getId() + " invalid value " + condition);
                        }
                    }
                }
            } catch (Exception e) {
                throw new IllegalStateException(resource, e);
            }
            // Every registered entity block must survive the new ValueInput/ValueOutput format.
            if (block instanceof net.minecraft.world.level.block.EntityBlock entityBlock) {
                var state = block.defaultBlockState();
                BlockEntity entity = entityBlock.newBlockEntity(BlockPos.ZERO, state);
                if (entity != null) {
                    ItemStack wine = ((BottleBlockItem) ModItems.WINE.get()).getFilledStack(3);
                    if (entity instanceof com.github.ysbbbbbb.kaleidoscopetavern.blockentity.deco.StorageBlockEntity storage) {
                        storage.getItems().setStackInSlot(0, wine);
                    } else if (entity instanceof com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarCabinetBlockEntity cabinet) {
                        cabinet.setLeftItem(wine);
                        cabinet.setSingle(true);
                    } else if (entity instanceof PotionBottleBlockEntity bottle) {
                        bottle.setPotionStack(new ItemStack(Items.POTION));
                    } else if (entity instanceof ShakerBlockEntity shaker) {
                        shaker.getStorage().setStackInSlot(0, wine);
                    } else if (entity instanceof com.github.ysbbbbbb.kaleidoscopetavern.blockentity.mixology.SignatureCocktailBlockEntity cocktail) {
                        cocktail.setColor(0x42C1AB);
                        cocktail.setEffects(DrinkEffectResolver.entriesFor(h.getLevel().registryAccess(), ModItems.BLOODY_MARY.get(), 0));
                    }
                    var problems = new ProblemReporter.Collector();
                    var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(problems, h.getLevel().registryAccess());
                    entity.saveWithFullMetadata(output);
                    h.assertTrue(problems.isEmpty(), entry.getId() + " serialization errors: " + problems.getReport());
                    CompoundTag saved = output.buildResult();
                    var restored = BlockEntity.loadStatic(BlockPos.ZERO, state, saved, h.getLevel().registryAccess());
                    h.assertTrue(restored != null, "Block entity failed to reload: " + entry.getId());
                    h.assertValueEqual(restored.saveWithFullMetadata(h.getLevel().registryAccess()), saved,
                            "Stored block entity data: " + entry.getId());
                }
            }
        }
        h.succeed();
    }

    private static void shaker(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.recipeAccess().recipeMap().byType(ModRecipes.SHAKER_RECIPE.get());
        h.assertValueEqual(recipes.size(), 12, "shaker recipes");
        for (var holder : recipes) {
            var ingredients = holder.value().ingredients().stream()
                    .map(i -> new ItemStack(i.items().findFirst().orElseThrow())).toList();
            var input = new SimpleInput(ingredients);
            h.assertTrue(holder.value().matches(input, level), "Shaker recipe does not match its inputs: " + holder.id());
            h.assertTrue(!holder.value().assemble(input).isEmpty(), "Shaker result missing: " + holder.id());
        }
        var effects = DrinkEffectResolver.entriesFor(level.registryAccess(), ModItems.BLOODY_MARY.get(), 0);
        h.assertTrue(!effects.isEmpty(), "Cocktail effects unavailable");
        ItemStack cocktail = new ItemStack(ModItems.SIGNATURE_COCKTAIL.get());
        SignatureCocktailBlockItem.setColor(cocktail, 0x42C1AB);
        SignatureCocktailBlockItem.setEffects(cocktail, effects);
        var ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        var encoded = ItemStack.CODEC.encodeStart(ops, cocktail).getOrThrow();
        var decoded = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
        h.assertValueEqual(SignatureCocktailBlockItem.getColor(decoded), 0x42C1AB, "cocktail color");
        h.assertValueEqual(SignatureCocktailBlockItem.getEffects(decoded), effects, "cocktail effects");
        ItemStack tool = new ItemStack(ModItems.SHAKER.get());
        var storage = ShakerItem.getStorage(tool);
        storage.setStackInSlot(0, ((BottleBlockItem) ModItems.WINE.get()).getFilledStack(3));
        ShakerItem.setStorage(tool, storage);
        ShakerItem.setResult(tool, cocktail);
        decoded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, tool).getOrThrow()).getOrThrow();
        h.assertTrue(ShakerItem.getStorage(decoded).getStackInSlot(0).is(ModItems.WINE), "Shaker storage lost");
        h.assertTrue(ShakerItem.getResult(decoded).is(ModItems.SIGNATURE_COCKTAIL), "Shaker result lost");
        h.succeed();
    }

    private static void barrel(GameTestHelper h, boolean placed) {
        var level = h.getLevel();
        BlockPos relativeTapPos = new BlockPos(3, 2, 1);
        BlockPos tapPos = h.absolutePos(relativeTapPos);
        BlockPos below = tapPos.below();
        var barrel = placeBarrel(h, new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(tapPos, ModBlocks.TAP.get().defaultBlockState());
        var data = barrel.saveCustomOnly(level.registryAccess());
        data.putInt("brew_level", 3);
        data.putString("recipe_id", "kaleidoscope_tavern_test:" + (placed ? "placed_output" : "item_output"));
        barrel.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
        barrel.getOutput().set(0, ItemResource.of(Items.DIAMOND), 1);
        ItemEntity carrier;
        if (placed) {
            level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
            carrier = null;
        } else {
            level.setBlockAndUpdate(below, Blocks.AIR.defaultBlockState());
            carrier = new ItemEntity(level, below.getX() + 0.5, below.getY() + 0.5, below.getZ() + 0.5,
                    new ItemStack(Items.STICK, 2), 0, 0, 0);
            carrier.setNoGravity(true);
            level.addFreshEntity(carrier);
        }
        if (placed) {
            h.useBlock(relativeTapPos);
        } else {
            level.setBlockAndUpdate(tapPos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }
        h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, true);
        Runnable assertExtracted = () -> {
            h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, false);
            if (placed) h.assertTrue(level.getBlockState(below).isAir(), "Placed carrier was not consumed");
            else h.assertValueEqual(carrier.getItem().getCount(), 1, "item carrier consumption");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(below).inflate(0.1),
                    item -> item.getItem().is(Items.DIAMOND));
            h.assertValueEqual(drops.size(), 1, "non-block output drops");
            h.assertTrue(!barrel.isBrewing(), "Empty barrel did not reset");
        };

        if (placed) {
            int reopenDelay = 5;
            h.runAfterDelay(reopenDelay, () -> {
                h.useBlock(relativeTapPos);
                h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, false);
                h.useBlock(relativeTapPos);
                h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, true);
            });
            h.runAfterDelay(TAKE_DRINK_TICKS + 1, () -> {
                h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, true);
                h.assertTrue(level.getBlockState(below).is(Blocks.DIRT), "First deadline consumed the carrier after reopening");
            });
            h.runAfterDelay(reopenDelay + TAKE_DRINK_TICKS - 1, () -> {
                h.assertBlockProperty(relativeTapPos, TapBlock.OPEN, true);
                h.succeedWhen(assertExtracted);
            });
        } else {
            h.succeedWhen(assertExtracted);
        }
    }

    private static BarrelBlockEntity placeBarrel(GameTestHelper h, BlockPos relativePos) {
        var level = h.getLevel();
        var pos = h.absolutePos(relativePos);
        var block = ModBlocks.BARREL.get();
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, ItemStack.EMPTY);
        return (BarrelBlockEntity) level.getBlockEntity(pos);
    }

    private static void barrelIngredientAndBuckets(GameTestHelper h) {
        var base = new BlockPos(3, 1, 3);
        var lid = base.above(2);
        var barrel = placeBarrel(h, base);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var water = FluidResource.of(Fluids.WATER);
        barrel.getFluid().set(0, water, 1000);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 2));
        h.useBlock(lid, player);
        h.assertValueEqual(player.getInventory().countItem(Items.WATER_BUCKET), 1, "Barrel filled one bucket");
        h.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 1, "Barrel retained one empty bucket");
        h.assertValueEqual(barrel.getFluid().getAmountAsInt(0), 0, "Barrel drained 1000 mB");

        barrel.getFluid().set(0, water, 4000);
        for (int i = 0; i < 2; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            h.useBlock(lid, player);
            h.assertTrue(player.getMainHandItem().isEmpty(), "Barrel did not receive sword " + i);
        }
        h.assertValueEqual(barrel.getIngredient().getAmountAsInt(0), 1, "First sword in separate slot");
        h.assertValueEqual(barrel.getIngredient().getAmountAsInt(1), 1, "Second sword in separate slot");
        h.useBlock(lid, player);
        h.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "Barrel did not return sword");
        h.assertValueEqual(player.getMainHandItem().getCount(), 1, "Barrel returned a legal sword stack");
        h.succeed();
    }

    private static void barrelUnstackableResult(GameTestHelper h) {
        var level = h.getLevel();
        var base = new BlockPos(3, 1, 3);
        var barrel = placeBarrel(h, base);
        barrel.getFluid().set(0, FluidResource.of(Fluids.WATER), 4000);
        h.assertTrue(barrel.addIngredient(null, new ItemStack(Items.GOLDEN_CARROT, 2)), "Barrel rejected custom recipe input");
        barrel.closeLid(null);

        var tapPos = h.absolutePos(new BlockPos(3, 2, 1));
        var carrierPos = tapPos.below();
        level.setBlockAndUpdate(carrierPos, Blocks.DIRT.defaultBlockState());
        h.succeedWhen(() -> {
            h.assertTrue(barrel.isBrewing(), "Barrel did not start custom recipe");
            h.assertTrue(barrel.getOutput().getResource(0).is(Items.IRON_SWORD), "Missing unstackable output");
            h.assertValueEqual(barrel.getOutput().getAmountAsInt(0), 2, "Unstackable output batch size");

            var restored = new BarrelBlockEntity(h.absolutePos(base), barrel.getBlockState());
            var problems = new ProblemReporter.Collector();
            var registries = level.registryAccess();
            restored.loadWithComponents(TagValueInput.create(problems, registries, barrel.getUpdateTag(registries)));
            h.assertTrue(problems.isEmpty(), "Batch count could not read saved/update tag: " + problems.getReport());
            h.assertTrue(restored.getOutput().getResource(0).is(Items.IRON_SWORD), "Batch item lost in saved/update tag");
            h.assertValueEqual(restored.getOutput().getAmountAsInt(0), 2, "Batch count in saved/update tag");

            barrel.doTapExtract(level, tapPos);
            h.assertValueEqual(barrel.getOutput().getAmountAsInt(0), 1, "Only one output share consumed");
            h.assertTrue(level.getBlockState(carrierPos).isAir(), "Carrier not consumed");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(carrierPos),
                    item -> item.getItem().is(Items.IRON_SWORD));
            h.assertValueEqual(drops.size(), 1, "Single unstackable drop");
            h.assertValueEqual(drops.getFirst().getItem().getCount(), 1, "Legal drop stack size");
        });
    }

    private static void cocktailDrinkingSound(GameTestHelper h) {
        class DrinkingPlayer extends Player {
            int drinkSounds;

            DrinkingPlayer() {
                super(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "drink-test"));
            }

            @Override public GameType gameMode() { return GameType.SURVIVAL; }
            @Override public boolean isClientAuthoritative() { return false; }

            @Override
            public void playSound(SoundEvent sound, float volume, float pitch) {
                if (sound == SoundEvents.GENERIC_DRINK.value()) drinkSounds++;
            }
        }
        for (var entry : ModItems.ITEMS.getEntries().stream()
                .sorted(Comparator.comparing(item -> item.getId().toString())).toList()) {
            if (!(entry.get() instanceof CocktailBlockItem)) continue;
            var player = new DrinkingPlayer();
            player.setPos(h.absolutePos(new BlockPos(1, 1, 1)).getBottomCenter());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(entry.get()));
            entry.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.isUsingItem(), "Cocktail did not start drinking: " + entry.getId());
            for (int tick = 0; tick < 31; tick++) player.tick();
            h.assertTrue(player.drinkSounds > 0, "No sound while drinking: " + entry.getId());
            int drinkingSounds = player.drinkSounds;
            player.tick();
            h.assertValueEqual(player.drinkSounds, drinkingSounds + 1, "Final drinking sound: " + entry.getId());
            h.assertTrue(player.getMainHandItem().is(ModItems.EMPTY_GLASSWARE), "Cocktail did not return its glass: " + entry.getId());
            h.assertTrue(!player.isUsingItem(), "Cocktail did not finish after 32 ticks: " + entry.getId());
        }
        h.succeed();
    }
}
