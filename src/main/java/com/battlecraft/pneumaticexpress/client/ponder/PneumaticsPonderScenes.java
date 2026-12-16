package com.battlecraft.pneumaticexpress.client.ponder;

import com.battlecraft.pneumaticexpress.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PneumaticsPonderScenes {

    private static BlockState horizontalPipeX(FluidPipeBlock block) {
        return block.defaultBlockState()
                .setValue(FluidPipeBlock.EAST, true)
                .setValue(FluidPipeBlock.WEST, true)
                .setValue(FluidPipeBlock.NORTH, false)
                .setValue(FluidPipeBlock.SOUTH, false)
                .setValue(FluidPipeBlock.UP, false)
                .setValue(FluidPipeBlock.DOWN, false);
    }

    private static void spawnItem(CreateSceneBuilder scene, ItemStack stack, List<Vec3> path, float ticks,
                                  float delay, boolean fadeIn, boolean fadeOut) {
        scene.addInstruction(s -> s.addElement(
                new PneumaticPonderItemElement(stack, path, ticks)
                        .delay(delay)
                        .fadeScale(fadeIn, fadeOut)
        ));
    }

    public static void pumpTransport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_pump_transport", "Pneumatic Item Transport");
        scene.configureBasePlate(0, 0, 5);
        scene.addInstruction(s -> s.getWorld().setBounds(
                new net.minecraft.world.level.levelgen.structure.BoundingBox(0, 0, 0, 4, 2, 4)));
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos chestInPos = util.grid().at(4, 1, 2);
        BlockPos pumpPos = util.grid().at(3, 1, 2);
        BlockPos pipe1Pos = util.grid().at(2, 1, 2);
        BlockPos pipe2Pos = util.grid().at(1, 1, 2);
        BlockPos chestOutPos = util.grid().at(0, 1, 2);
        BlockPos cogPos = util.grid().at(3, 1, 1);
        BlockPos motorPos = util.grid().at(4, 1, 1);

        scene.world().setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(PumpBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(pipe1Pos, horizontalPipeX(ModBlocks.TRANSPARENT_FLUID_PIPE.get()), false);
        scene.world().setBlock(pipe2Pos, horizontalPipeX(ModBlocks.CLEAR_FLUID_PIPE.get()), false);
        scene.world().setBlock(chestInPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(chestOutPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.EAST), false);
        scene.world().setBlock(cogPos, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(CogWheelBlock.AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.WEST), false);

        Selection pump = util.select().position(pumpPos);
        Selection pipes = util.select().fromTo(pipe2Pos, pipe1Pos);
        Selection drive = util.select().fromTo(cogPos, motorPos);
        Selection chestIn = util.select().position(chestInPos);
        Selection chestOut = util.select().position(chestOutPos);

        // 1. Show pump & transparent pipes
        scene.world().showSection(pump, Direction.DOWN);
        scene.idle(4);
        scene.world().showSection(pipes, Direction.DOWN);
        scene.idle(8);

        scene.overlay().showText(65)
                .text("The pump creates airflow through the pipes.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(pumpPos));
        scene.idle(75);

        // 2. Connect real cogwheel + motor and start airflow
        scene.world().showSection(drive, Direction.SOUTH);
        scene.world().setKineticSpeed(drive, 64);
        scene.world().setKineticSpeed(pump, -64);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.effects().emitParticles(
                util.vector().centerOf(pipe1Pos).add(0.25, 0, 0),
                scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(-0.08, 0.0, 0.0)),
                0.25f,
                25
        );
        scene.idle(30);

        // 3. Chest intake -> rapid pipe transport into destination chest
        scene.world().showSection(chestIn, Direction.WEST);
        scene.idle(8);
        scene.world().showSection(chestOut, Direction.EAST);
        scene.idle(8);

        scene.overlay().showText(65)
                .text("The rear end pulls items from containers.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(chestInPos));
        scene.idle(70);

        Vec3 pChestIn = util.vector().centerOf(chestInPos).subtract(0.15, 0, 0);
        Vec3 pPump = util.vector().centerOf(pumpPos);
        Vec3 pChestOut = util.vector().centerOf(chestOutPos).add(0.15, 0, 0);
        List<Vec3> fullRun = List.of(pChestIn, pPump, pChestOut);

        scene.overlay().showText(75)
                .text("Items travel rapidly along the pump's arrow.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(pipe1Pos));

        spawnItem(scene, new ItemStack(Items.COPPER_INGOT, 16), fullRun, 38, 0, true, true);
        spawnItem(scene, new ItemStack(Items.GOLD_INGOT, 8), fullRun, 38, 13, true, true);
        spawnItem(scene, new ItemStack(Items.IRON_INGOT, 12), fullRun, 38, 26, true, true);
        scene.effects().emitParticles(
                util.vector().centerOf(pipe1Pos),
                scene.effects().simpleParticleEmitter(ParticleTypes.POOF, new Vec3(-0.09, 0.0, 0.0)),
                0.2f,
                40
        );
        scene.idle(82);

        // 4. Open outlet ejection vs chest insertion
        scene.overlay().showText(75)
                .text("At the outlet, items enter a container or eject out.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(chestOutPos));

        scene.world().hideSection(chestOut, Direction.DOWN);
        scene.idle(14);

        Vec3 pOutletMouth = util.vector().blockSurface(pipe2Pos, Direction.WEST).add(-0.02, 0, 0);
        spawnItem(scene, new ItemStack(Items.DIAMOND, 1), List.of(pChestIn, pPump, pOutletMouth), 28, 0, true, false);
        scene.idle(28);
        ElementLink<EntityElement> ejectedItem = scene.world().createItemEntity(
                pOutletMouth,
                new Vec3(-0.07, 0.13, 0.0),
                new ItemStack(Items.DIAMOND, 1)
        );
        scene.idle(45);
        scene.world().modifyEntity(ejectedItem, Entity::discard);

        // 5. Floor vacuum into open intake
        scene.world().hideSection(chestIn, Direction.UP);
        scene.idle(14);

        Vec3 floorItemPos = util.vector().centerOf(chestInPos).add(0.15, -0.35, 0);
        ElementLink<EntityElement> looseItem = scene.world().createItemEntity(
                floorItemPos.add(0, 0.05, 0),
                Vec3.ZERO,
                new ItemStack(Items.RAW_IRON, 8)
        );

        scene.overlay().showText(75)
                .text("Open intake ends vacuum loose items off the ground.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(floorItemPos.add(0, 0.25, 0));

        scene.effects().emitParticles(
                floorItemPos.add(0, 0.15, 0),
                scene.effects().simpleParticleEmitter(ParticleTypes.POOF, new Vec3(-0.07, 0.025, 0)),
                0.35f,
                28
        );
        scene.idle(24);

        scene.world().modifyEntity(looseItem, Entity::discard);
        Vec3 pIntakeMouth = util.vector().blockSurface(pumpPos, Direction.EAST).add(0.05, 0, 0);
        List<Vec3> vacuumPath = List.of(
                floorItemPos.add(0, 0.15, 0),
                pIntakeMouth,
                pPump,
                pOutletMouth
        );
        spawnItem(scene, new ItemStack(Items.RAW_IRON, 8), vacuumPath, 34, 0, false, false);
        scene.idle(34);
        scene.world().createItemEntity(
                pOutletMouth,
                new Vec3(-0.06, 0.12, 0.0),
                new ItemStack(Items.RAW_IRON, 8)
        );
        scene.idle(45);
    }

    public static void smartPipeSorting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_smart_pipe_sorting", "Smart Pipe Sorting");
        scene.configureBasePlate(0, 0, 6);
        scene.addInstruction(s -> s.getWorld().setBounds(
                new net.minecraft.world.level.levelgen.structure.BoundingBox(0, 0, 0, 5, 2, 5)));
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos chestInPos = util.grid().at(5, 1, 2);
        BlockPos pumpPos = util.grid().at(4, 1, 2);
        BlockPos cogPos = util.grid().at(4, 1, 1);
        BlockPos motorPos = util.grid().at(5, 1, 1);
        BlockPos pipeInPos = util.grid().at(3, 1, 2);
        BlockPos junctionPos = util.grid().at(2, 1, 2);
        BlockPos smartIronPos = util.grid().at(2, 1, 1);
        BlockPos smartGoldPos = util.grid().at(2, 1, 3);
        BlockPos overflowPos = util.grid().at(1, 1, 2);

        BlockPos chestIronPos = util.grid().at(2, 1, 0);
        BlockPos chestGoldPos = util.grid().at(2, 1, 4);
        BlockPos chestOverflowPos = util.grid().at(0, 1, 2);

        scene.world().setBlock(chestInPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(PumpBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(cogPos, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(CogWheelBlock.AXIS, Direction.Axis.X), false);
        scene.world().setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.WEST), false);
        scene.world().setBlock(pipeInPos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X), false);
        scene.world().setBlock(junctionPos, AllBlocks.FLUID_PIPE.getDefaultState()
                .setValue(FluidPipeBlock.EAST, true)
                .setValue(FluidPipeBlock.WEST, true)
                .setValue(FluidPipeBlock.NORTH, true)
                .setValue(FluidPipeBlock.SOUTH, true)
                .setValue(FluidPipeBlock.UP, false)
                .setValue(FluidPipeBlock.DOWN, false), false);
        scene.world().setBlock(smartIronPos, AllBlocks.SMART_FLUID_PIPE.getDefaultState()
                .setValue(SmartFluidPipeBlock.FACE, AttachFace.FLOOR)
                .setValue(SmartFluidPipeBlock.FACING, Direction.NORTH), false);
        scene.world().setBlock(smartGoldPos, AllBlocks.SMART_FLUID_PIPE.getDefaultState()
                .setValue(SmartFluidPipeBlock.FACE, AttachFace.FLOOR)
                .setValue(SmartFluidPipeBlock.FACING, Direction.SOUTH), false);
        scene.world().setBlock(overflowPos, horizontalPipeX(ModBlocks.CLEAR_FLUID_PIPE.get()), false);
        scene.world().setBlock(chestIronPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.SOUTH), false);
        scene.world().setBlock(chestGoldPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH), false);
        scene.world().setBlock(chestOverflowPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.EAST), false);

        Selection allPipes = util.select().fromTo(1, 1, 1, 4, 1, 3)
                .substract(util.select().position(cogPos));
        Selection drive = util.select().fromTo(cogPos, motorPos);
        Selection chests = util.select().position(chestInPos)
                .add(util.select().position(chestIronPos))
                .add(util.select().position(chestGoldPos))
                .add(util.select().position(chestOverflowPos));

        scene.world().showSection(allPipes, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.NORTH);
        scene.world().showSection(chests, Direction.DOWN);
        scene.world().setKineticSpeed(drive, 64);
        scene.world().setKineticSpeed(util.select().position(pumpPos), -64);
        scene.idle(14);

        scene.overlay().showText(65)
                .text("Smart Pipes sort items at junctions.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(junctionPos));
        scene.idle(75);

        // Configure filters on Smart Pipes
        Vec3 ironSlot = util.vector().blockSurface(smartIronPos, Direction.UP).subtract(0, 0.1, 0);
        scene.overlay().showFilterSlotInput(ironSlot, Direction.UP, 35);
        scene.overlay().showControls(ironSlot, Pointing.DOWN, 35)
                .rightClick()
                .withItem(new ItemStack(Items.IRON_INGOT));
        scene.idle(12);
        scene.world().setFilterData(
                util.select().position(smartIronPos),
                SmartBlockEntity.class,
                new ItemStack(Items.IRON_INGOT)
        );
        scene.idle(28);

        Vec3 goldSlot = util.vector().blockSurface(smartGoldPos, Direction.UP).subtract(0, 0.1, 0);
        scene.overlay().showFilterSlotInput(goldSlot, Direction.UP, 35);
        scene.overlay().showControls(goldSlot, Pointing.DOWN, 35)
                .rightClick()
                .withItem(new ItemStack(Items.GOLD_INGOT));
        scene.idle(12);
        scene.world().setFilterData(
                util.select().position(smartGoldPos),
                SmartBlockEntity.class,
                new ItemStack(Items.GOLD_INGOT)
        );
        scene.idle(28);

        Vec3 pChestIn = util.vector().centerOf(chestInPos).subtract(0.15, 0, 0);
        Vec3 pPump = util.vector().centerOf(pumpPos);
        Vec3 pJunc = util.vector().centerOf(junctionPos);
        Vec3 pIron = util.vector().centerOf(chestIronPos).add(0, 0, 0.15);
        Vec3 pGold = util.vector().centerOf(chestGoldPos).subtract(0, 0, 0.15);
        Vec3 pOver = util.vector().centerOf(chestOverflowPos).add(0.15, 0, 0);

        List<Vec3> ironPath = List.of(pChestIn, pPump, pJunc, pIron);
        List<Vec3> goldPath = List.of(pChestIn, pPump, pJunc, pGold);
        List<Vec3> overPath = List.of(pChestIn, pPump, pJunc, pOver);

        scene.overlay().showText(75)
                .text("Filtered items turn into their matching branch.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(smartIronPos));

        // Smooth curved turns into Iron and Gold branches
        spawnItem(scene, new ItemStack(Items.IRON_INGOT, 1), ironPath, 46, 0, true, true);
        spawnItem(scene, new ItemStack(Items.GOLD_INGOT, 1), goldPath, 46, 22, true, true);
        scene.idle(28);
        scene.effects().indicateSuccess(smartIronPos);
        scene.idle(22);
        scene.effects().indicateSuccess(smartGoldPos);
        scene.overlay().chaseBoundingBoxOutline(
                PonderPalette.GREEN,
                smartIronPos,
                new net.minecraft.world.phys.AABB(smartIronPos),
                20
        );
        scene.idle(32);

        // Straight overflow branch
        scene.overlay().showText(70)
                .text("Unmatched items continue straight to overflow.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(overflowPos));

        spawnItem(scene, new ItemStack(Items.COPPER_INGOT, 1), overPath, 44, 0, true, true);
        spawnItem(scene, new ItemStack(Items.IRON_INGOT, 1), ironPath, 46, 18, true, true);
        scene.idle(75);
    }
}
