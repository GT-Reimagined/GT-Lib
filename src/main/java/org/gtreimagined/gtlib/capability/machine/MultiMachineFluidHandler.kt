package org.gtreimagined.gtlib.capability.machine

import net.minecraftforge.fluids.capability.templates.FluidTank
import org.gtreimagined.gtlib.blockentity.multi.BlockEntityMultiMachine
import org.gtreimagined.gtlib.capability.IComponentHandler
import org.gtreimagined.gtlib.capability.fluid.FluidTanks
import java.util.*
import java.util.stream.Collectors
import java.util.stream.Stream
import kotlin.collections.flatMap

open class MultiMachineFluidHandler<T : BlockEntityMultiMachine<T>>(tile: T) : MachineFluidHandler<T>(tile) {
    var inputs: List<MachineFluidHandler<*>> = listOf()
    var outputs: List<MachineFluidHandler<*>> = listOf()

    init {
        tanks.clear()
    }

    protected fun cacheInputs() {
        inputs = tile.getComponentsByHandlerId(inputComponentString()).stream()
            .map { it.getFluidHandler() }
            .map { it.get() }
            .sorted { a, b -> this.compareInputHatches(a, b) }
            .toList()
        tanks[FluidTankType.INPUT] = FluidTanks(
            inputs.stream()
                .filter { it.inputTanks != null }
                .flatMap {
                    val inputTanks = it.inputTanks ?: return@flatMap Stream.empty()
                    Arrays.stream(inputTanks.backingTanks)
                }.toList()
        )
    }

    protected open fun compareInputHatches(a: MachineFluidHandler<*>?, b: MachineFluidHandler<*>?): Int {
        return 0
    }

    protected open fun inputComponentString(): String {
        return "fluid_input"
    }

    protected open fun outputComponentString(): String {
        return "fluid_output"
    }

    protected fun cacheOutputs() {
        outputs = tile.getComponentsByHandlerId(outputComponentString()).stream()
            .map { it.getFluidHandler() }
            .map { it.get() }
            .sorted { a, b -> this.compareOutputHatches(a, b) }
            .toList()
        tanks[FluidTankType.OUTPUT] = FluidTanks(
            outputs.stream()
                .filter { it.outputTanks != null }
                .flatMap {
                    val outputTanks = it.outputTanks ?: return@flatMap Stream.empty()
                    Arrays.stream(outputTanks.backingTanks)
                }.toList()
        )
    }

    protected open fun compareOutputHatches(a: MachineFluidHandler<*>?, b: MachineFluidHandler<*>?): Int {
        return 0
    }

    open fun invalidate() {
        tanks.clear()
        inputs = listOf()
        outputs = listOf()
    }

    open fun onStructureBuild() {
        cacheInputs()
        cacheOutputs()
    }
}
