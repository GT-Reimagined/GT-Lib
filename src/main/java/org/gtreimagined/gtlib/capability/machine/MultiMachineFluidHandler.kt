package org.gtreimagined.gtlib.capability.machine

import org.gtreimagined.gtlib.blockentity.multi.BlockEntityMultiMachine
import org.gtreimagined.gtlib.capability.fluid.FluidTanks
import java.util.*
import java.util.stream.Stream

open class MultiMachineFluidHandler<T : BlockEntityMultiMachine<T>>(tile: T) : MachineFluidHandler<T>(tile) {
    var inputHatches: List<MachineFluidHandler<*>> = listOf()
    var outputHatches: List<MachineFluidHandler<*>> = listOf()

    init {
        tanks.clear()
    }

    protected fun cacheInputs() {
        inputHatches = tile.getComponentsByHandlerId(inputComponentString()).stream()
            .map { it.getFluidHandler() }
            .map { it.get() }
            .sorted { a, b -> this.compareInputHatches(a, b) }
            .toList()
        tanks[FluidTankType.INPUT] = FluidTanks(
            inputHatches.stream()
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
        outputHatches = tile.getComponentsByHandlerId(outputComponentString()).stream()
            .map { it.getFluidHandler() }
            .map { it.get() }
            .sorted { a, b -> this.compareOutputHatches(a, b) }
            .toList()
        tanks[FluidTankType.OUTPUT] = FluidTanks(
            outputHatches.stream()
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
        inputHatches = listOf()
        outputHatches = listOf()
    }

    open fun onStructureBuild() {
        cacheInputs()
        cacheOutputs()
    }
}
