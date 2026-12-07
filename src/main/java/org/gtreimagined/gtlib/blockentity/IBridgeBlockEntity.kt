package org.gtreimagined.gtlib.blockentity

import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntity

interface IBridgeBlockEntity {
    fun getBridgedBlockEntity(side: Direction) : BlockEntity?
}