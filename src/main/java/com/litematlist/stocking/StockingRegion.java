package com.litematlist.stocking;

import com.litematlist.LitematicReader;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

//#if MC < 260102
/**
 * 备货区域：记录一次投影选区内解析出的容器材料快照，以及它被“添加至”的材料列表/项目。
 * 仅 1.21.10 启用。
 */
//#else
//$$ /**
 //$$ * 备货区域：记录一次投影选区内解析出的容器材料快照，以及它被“添加至”的材料列表/项目。
 //$$ */
//#endif
public class StockingRegion {

    public final String id;
    public String name;
    public final String dimension;
    public final int minX;
    public final int minY;
    public final int minZ;
    public final int maxX;
    public final int maxY;
    public final int maxZ;
    public final List<LitematicReader.MaterialEntry> materials = new ArrayList<>();

    /** 是否置顶（置顶项排在最前，仅影响显示顺序） */
    public boolean pinned = false;

    /** 绑定的材料列表路径；与 boundProject 二选一 */
    public String boundPath = null;

    /** 绑定的项目文件夹名；与 boundPath 二选一 */
    public String boundProject = null;

    public String hotkey = "";

    public StockingRegion(
            String id,
            String name,
            String dimension,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {
        this.id = id;
        this.name = name;
        this.dimension = dimension;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }

    public boolean isBound() {
        return (boundPath != null && !boundPath.isEmpty())
                || (boundProject != null && !boundProject.isEmpty());
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= minX
                && pos.getX() <= maxX
                && pos.getY() >= minY
                && pos.getY() <= maxY
                && pos.getZ() >= minZ
                && pos.getZ() <= maxZ;
    }

    public int itemKindCount() {
        return materials.size();
    }

    public long totalItemCount() {
        long total = 0L;
        for (LitematicReader.MaterialEntry entry : materials) {
            total += entry.totalCount();
        }
        return total;
    }
}
