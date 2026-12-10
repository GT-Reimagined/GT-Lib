package org.gtreimagined.gtlib.blockentity

import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntity
import org.gtreimagined.gtlib.machine.Tier

interface IBridgeBlockEntity {
    fun getBridgedBlockEntity(side: Direction) : BlockEntity?

    fun canBridgeBlockEntity(tier: Tier, blockEntity: BlockEntity): Boolean
}