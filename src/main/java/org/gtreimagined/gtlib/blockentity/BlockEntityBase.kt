package org.gtreimagined.gtlib.blockentity

import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.Connection
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import org.gtreimagined.gtlib.GTAPI
import org.gtreimagined.gtlib.GTLib
import org.gtreimagined.gtlib.capability.Dispatch
import org.gtreimagined.gtlib.util.getOffsetFacing
import org.gtreimagined.gtlib.util.markTileForNBTSync
import org.gtreimagined.gtlib.util.markTileForRenderUpdate
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit

abstract class BlockEntityBase<T : BlockEntityBase<T>>(type: BlockEntityType<*>, pos: BlockPos, state: BlockState) :
    BlockEntity(type, pos, state) {
    @JvmField
    protected val dispatch: Dispatch = Dispatch()
    protected val blockEntityCache: Cache<Direction, BlockEntity> =
        CacheBuilder.newBuilder().expireAfterAccess(5, TimeUnit.MINUTES).build()

    fun getCachedBlockEntity(side: Direction): BlockEntity? {
        if (level == null) return null
        try {
            val entity: BlockEntity?
            if (!blockEntityCache.asMap().containsKey(side)) {
                entity = findBlockEntity(side)
                if (entity == null) return null
            } else {
                entity = null
            }
            val cached = blockEntityCache.get(side) { entity }
            if (cached.isRemoved) blockEntityCache.invalidate(side)
            return if (!cached.isRemoved) cached else getCachedBlockEntity(side)
        } catch (e: ExecutionException) {
            GTLib.LOGGER.error(e)
            return null
        }
    }

    protected open fun findBlockEntity(side: Direction): BlockEntity? {
        var entity: BlockEntity?
        entity = level!!.getBlockEntity(this.blockPos.relative(side))
        if (entity is IBridgeBlockEntity && this !is IBridgeBlockEntity) {
            entity = entity.getBridgedBlockEntity(side)
        }
        return entity
    }

    open fun onBlockUpdate(neighbor: BlockPos) {
        val facing = getOffsetFacing(this.blockPos, neighbor)
        if (facing != null) {
            blockEntityCache.invalidate(facing)
        }
    }

    override fun setRemoved() {
        super.setRemoved()
        onRemove()
    }

    open fun onRemove() {
    }

    val isClientSide: Boolean
        get() {
            val level = this.level ?: return GTAPI.isClientSide && GTAPI.isClientThread
            return level.isClientSide
        }

    val isServerSide: Boolean
        get() {
            val level = this.level ?: return !GTAPI.isClientSide || GTAPI.isClientThread
            return !level.isClientSide
        }


    //TODO pass constant StringBuilder
    open fun getInfo(simple: Boolean): MutableList<String> {
        val info: MutableList<String> = ObjectArrayList()
        if (!simple) info.add("Tile: " + javaClass.getSimpleName())
        return info
    }

    fun sidedSync(renderUpdate: Boolean) {
        if (this.remove) return
        val level = this.level ?: return
        if (!level.isClientSide) {
            this.setChanged()
            markTileForNBTSync(this)
        } else if (renderUpdate) {
            markTileForRenderUpdate(this)
        }
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun onDataPacket(net: Connection, pkt: ClientboundBlockEntityDataPacket) {
        val compoundtag = pkt.tag
        if (compoundtag != null) {
            load(compoundtag)
        }
        //handleUpdateTag(pkt.getTag());
        sidedSync(true)
    }

    class BlockEntityGetter<T : BlockEntity, U>(
        private val supplier: BlockEntitySupplier<T, U>,
        private val value: U
    ) : BlockEntityType.BlockEntitySupplier<T> {
        override fun create(pos: BlockPos, state: BlockState): T {
            return this.supplier.create(value, pos, state)
        }
    }

    interface BlockEntitySupplier<T : BlockEntity, U> {
        fun create(obj: U, pos: BlockPos, state: BlockState): T
    }
}
