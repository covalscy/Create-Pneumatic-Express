package com.battlecraft.pneumaticexpress.client.ponder;

import com.battlecraft.pneumaticexpress.client.ponder.PneumaticPonderItemElement;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.List;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.PonderElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;

public class PneumaticsPonderScenes {
    public static void pumpTransport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_pump_transport", "\u041f\u043d\u0435\u0432\u043c\u0430\u0442\u0438\u0447\u0435\u0441\u043a\u0430\u044f \u0442\u0440\u0430\u043d\u0441\u043f\u043e\u0440\u0442\u0438\u0440\u043e\u0432\u043a\u0430");
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().setBlocks(util.select().fromTo(0, 1, 0, 4, 4, 4), Blocks.AIR.defaultBlockState(), false);
        BlockPos pumpPos = util.grid().at(3, 1, 2);
        BlockPos chestInPos = util.grid().at(4, 1, 2);
        BlockPos glass1Pos = util.grid().at(2, 1, 2);
        BlockPos glass2Pos = util.grid().at(1, 1, 2);
        BlockPos chestOutPos = util.grid().at(0, 1, 2);
        scene.world().setBlock(pumpPos, (BlockState)AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue((Property)PumpBlock.FACING, (Comparable)Direction.WEST), false);
        scene.world().setBlock(chestInPos, (BlockState)Blocks.CHEST.defaultBlockState().setValue((Property)ChestBlock.FACING, (Comparable)Direction.WEST), false);
        scene.world().setBlock(glass1Pos, (BlockState)AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue((Property)GlassFluidPipeBlock.AXIS, (Comparable)Direction.Axis.X), false);
        scene.world().setBlock(glass2Pos, (BlockState)AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue((Property)GlassFluidPipeBlock.AXIS, (Comparable)Direction.Axis.X), false);
        scene.world().setBlock(chestOutPos, (BlockState)Blocks.CHEST.defaultBlockState().setValue((Property)ChestBlock.FACING, (Comparable)Direction.EAST), false);
        Selection kinetics = util.select().fromTo(3, 0, 0, 3, 1, 1);
        Selection pump = util.select().position(pumpPos);
        Selection chestIn = util.select().position(chestInPos);
        Selection pipes = util.select().fromTo(1, 1, 2, 2, 1, 2);
        Selection chestOut = util.select().position(chestOutPos);
        scene.world().showSection(pump, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pipes, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70).text("\u041f\u043e\u043c\u043f\u0430 \u0441\u043e\u0437\u0434\u0430\u0435\u0442 \u043f\u043e\u0442\u043e\u043a \u0432\u043e\u0437\u0434\u0443\u0445\u0430 \u0432 \u0442\u0440\u0443\u0431\u0430\u0445.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(pumpPos));
        scene.idle(80);
        scene.world().showSection(kinetics, Direction.NORTH);
        scene.world().setKineticSpeed(util.select().everywhere(), 64.0f);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.idle(25);
        scene.world().showSection(chestIn, Direction.WEST);
        scene.idle(10);
        scene.overlay().showText(70).text("\u0417\u0430\u0434\u043d\u0438\u0439 \u0442\u043e\u0440\u0435\u0446 \u0437\u0430\u0442\u044f\u0433\u0438\u0432\u0430\u0435\u0442 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u0438\u0437 \u0441\u0443\u043d\u0434\u0443\u043a\u0430.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(chestInPos));
        scene.idle(80);
        scene.world().showSection(chestOut, Direction.EAST);
        scene.idle(10);
        scene.overlay().showText(75).text("\u041f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u0431\u044b\u0441\u0442\u0440\u043e \u043b\u0435\u0442\u044f\u0442 \u043f\u043e \u043d\u0430\u043f\u0440\u0430\u0432\u043b\u0435\u043d\u0438\u044e \u0441\u0442\u0440\u0435\u043b\u043a\u0438.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(glass1Pos));
        Vec3 pStart = util.vector().centerOf(pumpPos);
        Vec3 pEnd = util.vector().centerOf(chestOutPos);
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.COPPER_INGOT, 16), List.of(pStart, pEnd), 35.0f)));
        scene.idle(15);
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.COPPER_INGOT, 8), List.of(pStart, pEnd), 35.0f)));
        scene.idle(45);
        scene.overlay().showText(70).text("\u041d\u0430 \u0432\u044b\u0445\u043e\u0434\u0435 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u043f\u043e\u043f\u0430\u0434\u0430\u044e\u0442 \u0432 \u0441\u0443\u043d\u0434\u0443\u043a \u0438\u043b\u0438 \u0432\u044b\u043b\u0435\u0442\u0430\u044e\u0442 \u043d\u0430\u0440\u0443\u0436\u0443.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(chestOutPos));
        scene.idle(80);
        scene.world().hideSection(chestIn, Direction.UP);
        scene.idle(15);
        scene.overlay().showText(70).text("\u041e\u0442\u043a\u0440\u044b\u0442\u044b\u0439 \u0442\u043e\u0440\u0435\u0446 \u0432\u0441\u0430\u0441\u044b\u0432\u0430\u0435\u0442 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u0441 \u043f\u043e\u043b\u0430.").attachKeyFrame().placeNearTarget().pointAt(util.vector().blockSurface(pumpPos, Direction.EAST));
        scene.idle(25);
        Vec3 floorSpawn = util.vector().centerOf(chestInPos).add(0.3, -0.35, 0.0);
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.RAW_IRON, 8), List.of(floorSpawn, pStart), 28.0f)));
        scene.idle(45);
        scene.idle(20);
    }

    public static void smartPipeSorting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pneumatic_smart_pipe_sorting", "\u0421\u043e\u0440\u0442\u0438\u0440\u043e\u0432\u043a\u0430 \u0443\u043c\u043d\u044b\u043c\u0438 \u0442\u0440\u0443\u0431\u0430\u043c\u0438");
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
        scene.world().setBlock(pumpPos, (BlockState)AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue((Property)PumpBlock.FACING, (Comparable)Direction.WEST), false);
        scene.world().setBlock(util.grid().at(3, 1, 2), (BlockState)AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue((Property)GlassFluidPipeBlock.AXIS, (Comparable)Direction.Axis.X), false);
        scene.world().setBlock(junctionPos, (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)AllBlocks.FLUID_PIPE.getDefaultState().setValue((Property)FluidPipeBlock.EAST, (Comparable)Boolean.valueOf(true))).setValue((Property)FluidPipeBlock.WEST, (Comparable)Boolean.valueOf(true))).setValue((Property)FluidPipeBlock.NORTH, (Comparable)Boolean.valueOf(true))).setValue((Property)FluidPipeBlock.SOUTH, (Comparable)Boolean.valueOf(true))).setValue((Property)FluidPipeBlock.UP, (Comparable)Boolean.valueOf(false))).setValue((Property)FluidPipeBlock.DOWN, (Comparable)Boolean.valueOf(false)), false);
        scene.world().setBlock(smartIronPos, (BlockState)((BlockState)AllBlocks.SMART_FLUID_PIPE.getDefaultState().setValue((Property)SmartFluidPipeBlock.FACE, (Comparable)AttachFace.FLOOR)).setValue((Property)SmartFluidPipeBlock.FACING, (Comparable)Direction.NORTH), false);
        scene.world().setBlock(smartGoldPos, (BlockState)((BlockState)AllBlocks.SMART_FLUID_PIPE.getDefaultState().setValue((Property)SmartFluidPipeBlock.FACE, (Comparable)AttachFace.FLOOR)).setValue((Property)SmartFluidPipeBlock.FACING, (Comparable)Direction.SOUTH), false);
        scene.world().setBlock(overflowPos, (BlockState)AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue((Property)GlassFluidPipeBlock.AXIS, (Comparable)Direction.Axis.X), false);
        scene.world().setBlock(chestIronPos, (BlockState)Blocks.CHEST.defaultBlockState().setValue((Property)ChestBlock.FACING, (Comparable)Direction.SOUTH), false);
        scene.world().setBlock(chestGoldPos, (BlockState)Blocks.CHEST.defaultBlockState().setValue((Property)ChestBlock.FACING, (Comparable)Direction.NORTH), false);
        scene.world().setBlock(chestOverflowPos, (BlockState)Blocks.CHEST.defaultBlockState().setValue((Property)ChestBlock.FACING, (Comparable)Direction.EAST), false);
        Selection allPipes = util.select().fromTo(1, 1, 1, 4, 1, 3);
        Selection chests = util.select().position(chestIronPos).add(util.select().position(chestGoldPos)).add(util.select().position(chestOverflowPos));
        scene.world().showSection(allPipes, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(chests, Direction.DOWN);
        scene.world().setKineticSpeed(util.select().everywhere(), 64.0f);
        scene.idle(15);
        scene.overlay().showText(70).text("\u0423\u043c\u043d\u044b\u0435 \u0442\u0440\u0443\u0431\u044b (Smart Pipe) \u0441\u043e\u0440\u0442\u0438\u0440\u0443\u044e\u0442 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u043d\u0430 \u0440\u0430\u0437\u0432\u0438\u043b\u043a\u0430\u0445.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(junctionPos));
        scene.idle(80);
        scene.overlay().showControls(util.vector().centerOf(smartIronPos), Pointing.DOWN, 40).rightClick().withItem(new ItemStack((ItemLike)Items.IRON_INGOT));
        scene.idle(10);
        scene.world().modifyBlockEntity(smartIronPos, SmartBlockEntity.class, be -> {
            FilteringBehaviour filter = (FilteringBehaviour)BlockEntityBehaviour.get((BlockEntity)be, (BehaviourType)FilteringBehaviour.TYPE);
            if (filter != null) {
                filter.setFilter(new ItemStack((ItemLike)Items.IRON_INGOT));
            }
        });
        scene.idle(35);
        scene.overlay().showControls(util.vector().centerOf(smartGoldPos), Pointing.DOWN, 40).rightClick().withItem(new ItemStack((ItemLike)Items.GOLD_INGOT));
        scene.idle(10);
        scene.world().modifyBlockEntity(smartGoldPos, SmartBlockEntity.class, be -> {
            FilteringBehaviour filter = (FilteringBehaviour)BlockEntityBehaviour.get((BlockEntity)be, (BehaviourType)FilteringBehaviour.TYPE);
            if (filter != null) {
                filter.setFilter(new ItemStack((ItemLike)Items.GOLD_INGOT));
            }
        });
        scene.idle(35);
        scene.overlay().showText(70).text("\u041f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u043f\u043e \u0444\u0438\u043b\u044c\u0442\u0440\u0443 \u043f\u043e\u0432\u043e\u0440\u0430\u0447\u0438\u0432\u0430\u044e\u0442 \u0432 \u043d\u0430\u0441\u0442\u0440\u043e\u0435\u043d\u043d\u0443\u044e \u0442\u0440\u0443\u0431\u0443.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(smartIronPos));
        scene.idle(80);
        Vec3 pPump = util.vector().centerOf(pumpPos);
        Vec3 pJunc = util.vector().centerOf(junctionPos);
        Vec3 pIron = util.vector().centerOf(chestIronPos);
        Vec3 pGold = util.vector().centerOf(chestGoldPos);
        Vec3 pOver = util.vector().centerOf(chestOverflowPos);
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.IRON_INGOT, 1), List.of(pPump, pJunc, pIron), 40.0f)));
        scene.idle(50);
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.GOLD_INGOT, 1), List.of(pPump, pJunc, pGold), 40.0f)));
        scene.idle(50);
        scene.overlay().showText(70).text("\u041e\u0441\u0442\u0430\u043b\u044c\u043d\u044b\u0435 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b \u0438\u0434\u0443\u0442 \u043f\u0440\u044f\u043c\u043e \u0432 \u0441\u0431\u0440\u043e\u0441.").attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(overflowPos));
        scene.addInstruction(s -> s.addElement((PonderElement)new PneumaticPonderItemElement(new ItemStack((ItemLike)Items.COPPER_INGOT, 1), List.of(pPump, pJunc, pOver), 40.0f)));
        scene.idle(50);
        scene.idle(20);
    }
}

