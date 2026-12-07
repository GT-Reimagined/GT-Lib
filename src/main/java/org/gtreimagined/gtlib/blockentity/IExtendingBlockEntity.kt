package org.gtreimagined.gtlib.blockentity

import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntity

interface IExtendingBlockEntity {
    fun getExtendedBlockEntity(side: Direction): BlockEntity?
}
