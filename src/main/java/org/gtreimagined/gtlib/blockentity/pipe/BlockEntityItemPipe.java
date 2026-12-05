package org.gtreimagined.gtlib.blockentity.pipe;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.gtreimagined.gtlib.GTAPI;
import org.gtreimagined.gtlib.blockentity.IPreTickTile;
import org.gtreimagined.gtlib.capability.Dispatch;
import org.gtreimagined.gtlib.capability.item.ROCombinedInvWrapper;
import org.gtreimagined.gtlib.capability.item.TrackedItemHandler;
import org.gtreimagined.gtlib.capability.pipe.PipeItemHandler;
import org.gtreimagined.gtlib.cover.ICover;
import org.gtreimagined.gtlib.gui.SlotTypes;
import org.gtreimagined.gtlib.pipe.BlockItemPipe;
import org.gtreimagined.gtlib.pipe.TileTicker;
import org.gtreimagined.gtlib.pipe.types.ItemPipe;
import org.gtreimagined.gtlib.util.CodeUtils;
import org.gtreimagined.gtlib.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.gtreimagined.tesseract.api.Connectivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BlockEntityItemPipe<T extends ItemPipe<T>> extends BlockEntityPipe<T>
        implements IItemPipe, Dispatch.Sided<IItemHandler>, IPreTickTile {

    private int holder;
    private boolean restricted;
    private TrackedItemHandler<BlockEntityItemPipe<?>> inventory;

    public byte mLastReceivedFrom = 6, oLastReceivedFrom = 6;

    public BlockEntityItemPipe(T type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inventory = new TrackedItemHandler<>(this, SlotTypes.STORAGE, type.getCapacity(getPipeSize()), true, true, (g, i) -> true){
            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                ItemStack superInsert = super.insertItem(slot, stack, simulate);
                if (!simulate && superInsert.getCount() < stack.getCount()){
                    addTicker();
                }
                return superInsert;
            }
        };
        pipeCapHolder.set(() -> this);
        this.holder = 0;
        if (state.getBlock() instanceof BlockItemPipe<?> itemPipe){
            restricted = itemPipe.isRestricted();
        }
    }

    @Override
    protected void register() {
        //TesseractGraphWrappers.ITEM.registerConnector(getLevel(), getBlockPos().asLong(), this, isConnector());
    }

    @Override
    protected boolean deregister() {
        return true;
        //return TesseractGraphWrappers.ITEM.remove(getLevel(), getBlockPos().asLong());
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public int getCapacity() {
        return getPipeType().getCapacity(getPipeSize());
    }

    @Override
    public int getStepsize() {
        return getPipeType().getStepsize(getPipeSize()) * (restricted ? 100 : 1);
    }

    @Override
    public boolean connects(Direction direction) {
        return canConnect(direction.get3DDataValue());
    }

    @Override
    public boolean validate(Direction dir) {
        if (!super.validate(dir))
            return false;
        BlockEntity tile = getCachedBlockEntity(dir);
        if (tile == null)
            return false;
        return tile.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).isPresent();
    }

    @Override
    public Class<?> getCapClass() {
        return IItemHandler.class;
    }

    @Override
    public LazyOptional<IItemHandler> forSide(Direction side) {
        return LazyOptional.of(() -> new PipeItemHandler(side, this, coverHandler.orElse(null), inventory));
    }

    @Override
    public LazyOptional<? extends IItemHandler> forNullSide() {
        return LazyOptional.of(() -> new ROCombinedInvWrapper(inventory));
    }

    @Override
    public void onUnregisterPre() {

    }

    @Override
    public void onServerTickPre(Level level, BlockPos pos, boolean aFirst) {
        if (aFirst) {
            if (level.getGameTime() % 20 == 0) {
                holder = 0;
                if(!inventory.isEmpty() && !TileTicker.SERVER_TICK_PR2.contains(this)){
                    addTicker();
                }
            }
        } else if (level.getGameTime() % 10 == 0) {
            if (oLastReceivedFrom == mLastReceivedFrom && mLastReceivedFrom < 6) {
                boolean tUpdate = false;
                ArrayList<BlockEntityItemPipe<?>> tPipeList = new ArrayList<>();
                for (boolean temp = true; temp && !inventory.isEmpty() && getHolder() < getCapacity();) {
                    temp = false;
                    tPipeList.clear();
                    Set<BlockEntityItemPipe<?>> sortedPipeList = CodeUtils.sortByValuesAcending(scanPipes(this, new HashMap<>(), 0, false, false)).keySet();
                    for (BlockEntityItemPipe<?> tTileEntity : sortedPipeList) {
                        if (temp) break;
                        tPipeList.add(tTileEntity);
                        while (!temp && !inventory.isEmpty() && tTileEntity.sendItemStack(this)) {
                            tUpdate = true;
                            for (BlockEntityItemPipe<?> tPipe : tPipeList) if (!tPipe.incrementTransferCounter(1)) temp = true;
                        }
                    }
                }
                if (tUpdate) {
                    /*BlockEntity tDelegator = getCachedBlockEntity(Direction.values()[mLastReceivedFrom]);
                    if (tDelegator instanceof BlockEntityItemPipe<?> itemPipe) {
                        itemPipe.adjacentInventoryUpdated(tDelegator.mSideOfTileEntity, this);
                    }*/
                }
            }

            if (inventory.isEmpty()) {
                mLastReceivedFrom = 6;
                TileTicker.addTickFunction(() -> {
                    TileTicker.SERVER_TICK_PR2.remove(this);
                });
            }
            oLastReceivedFrom = mLastReceivedFrom;
        }
    }

    @Override
    public int getHolder() {
        return holder;
    }

    @Override
    public void setHolder(int holder) {
        this.holder = holder;        
    }

    public boolean insertItemStackIntoTileEntity(BlockEntityItemPipe<?> aSender, byte aSide) {
        if (aSide > 5) return false;
        Direction side = Direction.values()[aSide];
        if (canEmitItemsTo(side, aSender)) {
            BlockEntity tDelegator = getCachedBlockEntity(side);
            if (!(tDelegator instanceof BlockEntityPipe<?>) && tDelegator != null) {
                if (!(tDelegator instanceof HopperBlockEntity || tDelegator instanceof DispenserBlockEntity)) {
                    IItemHandler itemHandler = tDelegator.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).resolve().orElse(null);
                    if (itemHandler != null){
                        // special cases for the win...
                        ICover cover = coverHandler.map(c -> c.get(side)).orElse(ICover.empty);
                        for (int i = 0; i < aSender.inventory.getSize(); i++) {
                            ItemStack stack = aSender.inventory.getStackInSlot(i);
                            if (!stack.isEmpty()){
                                boolean transfered = false;
                                if (!cover.isEmpty()){
                                    if (cover.blocksOutput(IItemHandler.class, side)){
                                        return false;
                                    }
                                    if (cover.onTransfer(stack.copy(), false, true)){
                                        continue;
                                    }
                                    int count = stack.getCount();
                                    cover.onTransfer(stack, false, false);
                                    if (stack.getCount() < count){
                                        transfered = true;
                                    }
                                }

                                ItemStack inserted = Utils.insertItem(itemHandler, stack.copy(), true);
                                if (inserted.isEmpty()){
                                    Utils.insertItem(itemHandler, stack, false);
                                    aSender.inventory.extractItem(i, stack.getCount(), false);
                                    transfered = true;
                                } else if (inserted.getCount() < stack.getCount()) {
                                    stack = stack.copy();
                                    int actual = stack.getCount() - inserted.getCount();
                                    stack.setCount(stack.getCount() - inserted.getCount());
                                    Utils.insertItem(itemHandler, stack, false);
                                    aSender.inventory.extractItem(i, actual, false);
                                    transfered = true;
                                }
                                if (transfered) return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
    public boolean sendItemStack(BlockEntityItemPipe<?> aSender) {
        if (getHolder() < getCapacity()) {
            for (byte i = 0, j = (byte)level.random.nextInt(6); i < 6; i++) {
                if (insertItemStackIntoTileEntity(aSender, (byte)((i+j)%6))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void addInventoryDrops(List<ItemStack> drops) {
        super.addInventoryDrops(drops);
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) drops.add(stack);
        }
    }

    public boolean pipeCapacityCheck(){
        return getHolder() < getCapacity();
    }

    public boolean incrementTransferCounter(int amount){
        setHolder(getHolder() + amount);
        return pipeCapacityCheck();
    }

    public boolean canAcceptItemsFrom(Direction side, BlockEntityItemPipe<?> sender){
        return Connectivity.has(connection, side.get3DDataValue()) && coverHandler.map(c -> !c.blocksInput(IItemHandler.class, side)).orElse(true);
    }

    public boolean canEmitItemsTo(Direction side, BlockEntityItemPipe<?> sender){
        return (sender != this || side.get3DDataValue() != mLastReceivedFrom) && Connectivity.has(connection, side.get3DDataValue()) && coverHandler.map(c -> !c.blocksOutput(IItemHandler.class, side)).orElse(true);
    }

    private void addTicker(){
        if (this.level != null && !isServerSide()) return;
        if (this.level == null && GTAPI.isClientSide() && GTAPI.isClientThread()) return;
        if (!TileTicker.SERVER_TICK_PR2.contains(this)) {
            TileTicker.SERVER_TICK_PR2.add(this);
        }
    }

    @Override
    public void onRemove() {
        TileTicker.SERVER_TICK_PR2.remove(this);
        TileTicker.SERVER_TICK_PRE.remove(this);
        super.onRemove();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.isServerSide()) {
            TileTicker.SERVER_TICK_PRE.add(this);
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByte("lastReceivedFrom", mLastReceivedFrom);
        tag.putByte("oldLastReceivedFrom", oLastReceivedFrom);
        if (!inventory.isEmpty()){
            CompoundTag inventory = this.inventory.serializeNBT();
            tag.put("inventory", inventory);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        mLastReceivedFrom = tag.getByte("lastReceivedFrom");
        oLastReceivedFrom = tag.getByte("oldLastReceivedFrom");
        if (tag.contains("inventory")){
            inventory.deserializeNBT(tag.getCompound("inventory"));
            if (!inventory.isEmpty()){
                addTicker();
            }
        }
    }

    /**
     * @return a List of connected Item Pipes
     */
    public static Map<BlockEntityItemPipe<?>, Long> scanPipes(BlockEntityItemPipe<?> aPipe, Map<BlockEntityItemPipe<?>, Long> aMap, long aStep, boolean aSuckItems, boolean aIgnoreCapacity) {
        aStep += aPipe.getStepsize();
        // TODO Make this iterative instead of recursive.
        if (aIgnoreCapacity || aPipe.getHolder() < aPipe.getCapacity()) {
            if (aMap.get(aPipe) == null || aMap.get(aPipe) > aStep) {
                aMap.put(aPipe, aStep);
                for (Direction aSide : Direction.values()) {
                    if (aSuckItems) {
                        if (aPipe.canAcceptItemsFrom(aSide, null)) {
                            BlockEntity tDelegator = aPipe.getCachedBlockEntity(aSide);
                            if (tDelegator instanceof BlockEntityItemPipe<?> pipe && pipe.connects(aSide.getOpposite()) && pipe.canEmitItemsTo(aSide.getOpposite(), null)) {
                                scanPipes(pipe, aMap, aStep, aSuckItems, aIgnoreCapacity);
                            }
                        }
                    } else {
                        if (aPipe.canEmitItemsTo(aSide, null)) {
                            BlockEntity tDelegator = aPipe.getCachedBlockEntity(aSide);
                            if (tDelegator instanceof BlockEntityItemPipe<?> pipe) {
                                if (pipe.connects(aSide.getOpposite())) {
                                    if (pipe.canAcceptItemsFrom(aSide.getOpposite(), null)) {
                                        scanPipes(pipe, aMap, aStep, aSuckItems, aIgnoreCapacity);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return aMap;
    }
}
