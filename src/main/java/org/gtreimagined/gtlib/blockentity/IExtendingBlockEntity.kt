package org.gtreimagined.gtlib.blockentity

import it.unimi.dsi.fastutil.Pair
import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntity
import org.gtreimagined.gtlib.machine.Tier

interface IExtendingBlockEntity {
    fun getExtendedBlockEntity(side: Direction): Pair<Direction, BlockEntity?>

    fun canExtendBlockEntity(tier: Tier, blockEntity: BlockEntity): Boolean
}
