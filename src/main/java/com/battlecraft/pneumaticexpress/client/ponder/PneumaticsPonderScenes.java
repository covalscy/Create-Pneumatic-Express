package com.battlecraft.pneumaticexpress.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PneumaticsPonderScenes {

    public static void pumpTransport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_pump_transport", "Пневматическая транспортировка");
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().setBlocks(util.select().fromTo(0, 1, 0, 4, 4, 4), Blocks.AIR.defaultBlockState(), false);

        BlockPos pumpPos = util.grid().at(3, 1, 2);
        BlockPos chestInPos = util.grid().at(4, 1, 2);
        BlockPos glass1Pos = util.grid().at(2, 1, 2);
        BlockPos glass2Pos = util.grid().at(1, 1, 2);
        BlockPos chestOutPos = util.grid().at(0, 1, 2);

        scene.world().setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(PumpBlock.FACING, Direction.WEST), false);

        scene.world().setBlock(chestInPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.WEST), false);

        scene.world().setBlock(glass1Pos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X), false);

        scene.world().setBlock(glass2Pos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X), false);

        scene.world().setBlock(chestOutPos, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.EAST), false);

        Selection kinetics = util.select().fromTo(3, 0, 0, 3, 1, 1);
        Selection pump = util.select().position(pumpPos);
        Selection chestIn = util.select().position(chestInPos);
        Selection pipes = util.select().fromTo(1, 1, 2, 2, 1, 2);
        Selection chestOut = util.select().position(chestOutPos);

        // 1. Show pump and pipes
        scene.world().showSection(pump, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pipes, Direction.DOWN);
        scene.idle(10);

        scene.overlay().showText(70)
                .text("Помпа создает поток воздуха в трубах.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(pumpPos));
        scene.idle(80);

        // 2. Show power
        scene.world().showSection(kinetics, Direction.NORTH);
        scene.world().setKineticSpeed(util.select().everywhere(), 64);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.idle(25);

        // 3. Show intake suction from chest
        scene.world().showSection(chestIn, Direction.WEST);
        scene.idle(10);

        scene.overlay().showText(70)
                .text("Задний торец затягивает предметы из сундука.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(chestInPos));
        scene.idle(80);

        // 4. Smooth continuous gliding through glass pipes
        scene.world().showSection(chestOut, Direction.EAST);
        scene.idle(10);

        scene.overlay().showText(75)
                .text("Предметы быстро летят по направлению стрелки.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(glass1Pos));

        Vec3 pStart = util.vector().centerOf(pumpPos);
        Vec3 pEnd = util.vector().centerOf(chestOutPos);

        // Glide copper ingot 1 (35 ticks)
        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.COPPER_INGOT, 16),
                List.of(pStart, pEnd),
                35
        )));
        scene.idle(15);

        // Glide copper ingot 2 (35 ticks)
        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.COPPER_INGOT, 8),
                List.of(pStart, pEnd),
                35
        )));
        scene.idle(45);

        scene.overlay().showText(70)
                .text("На выходе предметы попадают в сундук или вылетают наружу.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(chestOutPos));
        scene.idle(80);

        // 5. Floor suction demo
        scene.world().hideSection(chestIn, Direction.UP);
        scene.idle(15);

        scene.overlay().showText(70)
                .text("Открытый торец всасывает предметы с пола.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(pumpPos, Direction.EAST));
        scene.idle(25);

        Vec3 floorSpawn = util.vector().centerOf(chestInPos).add(0.3, -0.35, 0);
        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.RAW_IRON, 8),
                List.of(floorSpawn, pStart),
                28
        )));

        scene.idle(45);
        scene.idle(20);
    }

    public static void smartPipeSorting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_smart_pipe_sorting", "Сортировка умными трубами");
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().setBlocks(util.select().fromTo(0, 1, 0, 4, 4, 4), Blocks.AIR.defaultBlockState(), false);

        BlockPos pumpPos = util.grid().at(4, 1, 2);
        BlockPos junctionPos = util.grid().at(2, 1, 2);
        BlockPos smartIronPos = util.grid().at(2, 1, 1);
        BlockPos smartGoldPos = util.grid().at(2, 1, 3);
        BlockPos overflowPos = util.grid().at(1, 1, 2);

        BlockPos chestIronPos = util.grid().at(2, 1, 0);
        BlockPos chestGoldPos = util.grid().at(2, 1, 4);
        BlockPos chestOverflowPos = util.grid().at(0, 1, 2);

        scene.world().setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(PumpBlock.FACING, Direction.WEST), false);

        scene.world().setBlock(util.grid().at(3, 1, 2), AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X), false);

        scene.world().setBlock(junctionPos, AllBlocks.FLUID_PIPE.getDefaultState()
                .setValue(FluidPipeBlock.EAST, true)
                .setValue(FluidPipeBlock.WEST, true)
                .setValue(FluidPipeBlock.NORTH, true)
                .setValue(FluidPipeBlock.SOUTH, true)
                .setValue(FluidPipeBlock.UP, false)
                .setValue(FluidPipeBlock.DOWN, false), false);

        scene.world().setBlock(smartIronPos, AllBlocks.SMART_FLUID_PIPE.getDefaultState()
                .setValue(SmartFluidPipeBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(SmartFluidPipeBlock.FACING, Direction.NORTH), false);

        scene.world().setBlock(smartGoldPos, AllBlocks.SMART_FLUID_PIPE.getDefaultState()
                .setValue(SmartFluidPipeBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(SmartFluidPipeBlock.FACING, Direction.SOUTH), false);

        scene.world().setBlock(overflowPos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .setValue(GlassFluidPipeBlock.AXIS, Direction.Axis.X), false);

        scene.world().setBlock(chestIronPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), false);
        scene.world().setBlock(chestGoldPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), false);
        scene.world().setBlock(chestOverflowPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST), false);

        Selection allPipes = util.select().fromTo(1, 1, 1, 4, 1, 3);
        Selection chests = util.select().position(chestIronPos)
                .add(util.select().position(chestGoldPos))
                .add(util.select().position(chestOverflowPos));

        scene.world().showSection(allPipes, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(chests, Direction.DOWN);
        scene.world().setKineticSpeed(util.select().everywhere(), 64);
        scene.idle(15);

        scene.overlay().showText(70)
                .text("Умные трубы (Smart Pipe) сортируют предметы на развилках.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(junctionPos));
        scene.idle(80);

        // Set filter on Smart Iron Pipe
        scene.overlay().showControls(util.vector().centerOf(smartIronPos), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(Items.IRON_INGOT));
        scene.idle(10);
        scene.world().modifyBlockEntity(smartIronPos, SmartBlockEntity.class, be -> {
            FilteringBehaviour filter = BlockEntityBehaviour.get(be, FilteringBehaviour.TYPE);
            if (filter != null) filter.setFilter(new ItemStack(Items.IRON_INGOT));
        });
        scene.idle(35);

        // Set filter on Smart Gold Pipe
        scene.overlay().showControls(util.vector().centerOf(smartGoldPos), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(Items.GOLD_INGOT));
        scene.idle(10);
        scene.world().modifyBlockEntity(smartGoldPos, SmartBlockEntity.class, be -> {
            FilteringBehaviour filter = BlockEntityBehaviour.get(be, FilteringBehaviour.TYPE);
            if (filter != null) filter.setFilter(new ItemStack(Items.GOLD_INGOT));
        });
        scene.idle(35);

        scene.overlay().showText(70)
                .text("Предметы по фильтру поворачивают в настроенную трубу.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(smartIronPos));
        scene.idle(80);

        Vec3 pPump = util.vector().centerOf(pumpPos);
        Vec3 pJunc = util.vector().centerOf(junctionPos);
        Vec3 pIron = util.vector().centerOf(chestIronPos);
        Vec3 pGold = util.vector().centerOf(chestGoldPos);
        Vec3 pOver = util.vector().centerOf(chestOverflowPos);

        // 1. Animate Iron Ingot sorting to Iron Chest (40 ticks)
        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.IRON_INGOT, 1),
                List.of(pPump, pJunc, pIron),
                40
        )));
        scene.idle(50);

        // 2. Animate Gold Ingot sorting to Gold Chest (40 ticks)
        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.GOLD_INGOT, 1),
                List.of(pPump, pJunc, pGold),
                40
        )));
        scene.idle(50);

        // 3. Animate Copper Ingot falling back to Overflow Chest (40 ticks)
        scene.overlay().showText(70)
                .text("Остальные предметы идут прямо в сброс.")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(overflowPos));

        scene.addInstruction(s -> s.addElement(new PneumaticPonderItemElement(
                new ItemStack(Items.COPPER_INGOT, 1),
                List.of(pPump, pJunc, pOver),
                40
        )));
        scene.idle(50);
        scene.idle(20);
    }
}
