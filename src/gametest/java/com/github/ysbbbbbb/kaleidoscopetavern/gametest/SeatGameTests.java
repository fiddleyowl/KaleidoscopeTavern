package com.github.ysbbbbbb.kaleidoscopetavern.gametest;

import com.github.ysbbbbbb.kaleidoscopetavern.KaleidoscopeTavern;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.deco.BarStoolBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.entity.SitEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = KaleidoscopeTavern.MOD_ID)
public final class SeatGameTests {
    private static final Identifier SEATING = KaleidoscopeTavern.modLoc("seating");

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        if (!Boolean.getBoolean("kaleidoscope_tavern.port_tests")) return;
        event.register(Registries.TEST_FUNCTION, helper -> helper.register(SEATING, SeatGameTests::seating));
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        if (!Boolean.getBoolean("kaleidoscope_tavern.port_tests")) return;
        var environment = event.registerEnvironment(KaleidoscopeTavern.modLoc("seat_tests"));
        event.registerTest(SEATING, new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, SEATING),
                new TestData<>(environment, KaleidoscopeTavern.modLoc("port_test"), 40, 0, true)));
    }

    private static void seating(GameTestHelper helper) {
        BlockPos stool = new BlockPos(1, 1, 1);
        BlockPos sofa = new BlockPos(3, 1, 1);
        checkSeat(helper, stool, ModBlocks.WHITE_BAR_STOOL.get());
        checkSeat(helper, sofa, ModBlocks.BLUE_SOFA.get());
        helper.succeedWhen(() -> {
            helper.assertEntityNotPresent(SitEntity.TYPE, stool);
            helper.assertEntityNotPresent(SitEntity.TYPE, sofa);
            helper.assertTrue(helper.getBlockEntity(stool, BarStoolBlockEntity.class).getSitEntity() == null,
                    "The stool still references its departed seat");
        });
    }

    private static void checkSeat(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(pos, player);
        helper.assertTrue(player.getVehicle() instanceof SitEntity, "Right-clicking " + block + " did not mount the seat");
        var seat = (SitEntity) player.getVehicle();
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BarStoolBlockEntity stool) {
            helper.assertTrue(stool.getSitEntity() == seat, "The stool did not reference the occupied seat");
        }

        var otherPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(pos, otherPlayer);
        helper.assertTrue(!otherPlayer.isPassenger(), "A second player mounted the occupied seat");

        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        helper.assertTrue(!seat.save(output) && output.buildResult().isEmpty(), "The occupied seat was written to the save");
        player.stopRiding();
    }
}
