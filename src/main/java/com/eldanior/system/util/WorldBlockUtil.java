package com.eldanior.system.util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.asset.type.fluid.Fluid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

/**
 * Depuis l'API 0.7.x, World n'expose plus getBlockType/setBlock directement :
 * il faut passer par la section de chunk (ChunkStore) et ses composants ECS.
 */
public final class WorldBlockUtil {

    private WorldBlockUtil() {}

    public static BlockType getBlockType(World world, int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
        if (sectionRef == null || !sectionRef.isValid()) return null;

        Store<ChunkStore> store = chunkStore.getStore();
        BlockSection blockSection = store.getComponent(sectionRef, BlockSection.getComponentType());
        if (blockSection == null) return null;

        int blockId = blockSection.get(x, y, z);
        return BlockType.getAssetMap().getAsset(blockId);
    }

    /** Identifiant reseau (index d'asset) du bloc, -1 si la section n'est pas chargee. */
    public static int getBlockId(World world, int x, int y, int z) {
        BlockSection blockSection = section(world, x, y, z);
        return blockSection != null ? blockSection.get(x, y, z) : -1;
    }

    /** Index de rotation du bloc (0 = aucune), -1 si la section n'est pas chargee. */
    public static int getRotationIndex(World world, int x, int y, int z) {
        BlockSection blockSection = section(world, x, y, z);
        return blockSection != null ? blockSection.getRotationIndex(x, y, z) : -1;
    }

    /** Remplissage (filler) : != 0 pour les parties secondaires d'un bloc multi-cases, -1 si non charge. */
    public static int getFiller(World world, int x, int y, int z) {
        BlockSection blockSection = section(world, x, y, z);
        return blockSection != null ? blockSection.getFiller(x, y, z) : -1;
    }

    private static BlockSection section(World world, int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
        if (sectionRef == null || !sectionRef.isValid()) return null;
        return chunkStore.getStore().getComponent(sectionRef, BlockSection.getComponentType());
    }

    /**
     * Pose un fluide (ex. "Lava_Source") a son niveau maximal, ou le retire (fluidId null). Le fluide n'est PAS mis
     * en ecoulement (pas de setTicking) : il reste en place, sans se propager.
     */
    public static boolean setFluid(World world, int x, int y, int z, String fluidId) {
        int id = 0;
        byte level = 0;
        if (fluidId != null) {
            id = Fluid.getAssetMap().getIndex(fluidId);
            Fluid fluid = id > 0 ? Fluid.getAssetMap().getAsset(id) : null;
            if (fluid == null) return false;
            level = (byte) fluid.getMaxFluidLevel();
        }
        FluidSection fluids = fluidSection(world, x, y, z);
        return fluids != null && fluids.setFluid(x, y, z, id, level);
    }

    /** Identifiant (index) du fluide present, 0 si aucun, -1 si la section n'est pas chargee. */
    public static int getFluidIndex(World world, int x, int y, int z) {
        FluidSection fluids = fluidSection(world, x, y, z);
        return fluids != null ? fluids.getFluidId(x, y, z) : -1;
    }

    private static FluidSection fluidSection(World world, int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
        if (sectionRef == null || !sectionRef.isValid()) return null;
        return chunkStore.getStore().getComponent(sectionRef, FluidSection.getComponentType());
    }

    public static void setBlock(World world, int x, int y, int z, String blockTypeId) {
        setBlock(world, x, y, z, blockTypeId, 0);
    }

    public static void setBlock(World world, int x, int y, int z, String blockTypeId, int rotation) {
        BlockType blockType = BlockType.fromString(blockTypeId);
        if (blockType == null) return;

        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
        if (sectionRef == null || !sectionRef.isValid()) return;

        BlockOperations.setBlock(chunkStore, sectionRef, x, y, z,
                BlockType.getAssetMap().getIndex(blockType.getId()), blockType, rotation, 0, 0);
    }

    /** Premiere case libre au-dessus d'un sol solide, cherchee de y0 + 3 a y0 - 4 (y0 si rien trouve). */
    public static int surfaceY(World world, int x, int y0, int z) {
        for (int y = y0 + 3; y >= y0 - 4; y--) {
            BlockType t = getBlockType(world, x, y, z), above = getBlockType(world, x, y + 1, z);
            if (t != null && t.getMaterial() == com.hypixel.hytale.protocol.BlockMaterial.Solid
                    && above != null && above.getMaterial() != com.hypixel.hytale.protocol.BlockMaterial.Solid) return y + 1;
        }
        return y0;
    }

    /** Bloc charge et non solide (air, herbe, fluide...). */
    public static boolean isPassable(World world, int x, int y, int z) {
        BlockType t = getBlockType(world, x, y, z);
        return t != null && t.getMaterial() != com.hypixel.hytale.protocol.BlockMaterial.Solid;
    }

    /** Bloc charge et solide. */
    public static boolean isSolid(World world, int x, int y, int z) {
        BlockType t = getBlockType(world, x, y, z);
        return t != null && t.getMaterial() == com.hypixel.hytale.protocol.BlockMaterial.Solid;
    }

    /** Bloc de base d'un bloc a plusieurs cases (le bloc lui-meme s'il n'est pas une case de remplissage). */
    public static org.joml.Vector3i baseBlock(World world, org.joml.Vector3i at) {
        int filler = getFiller(world, at.x(), at.y(), at.z());
        if (filler <= 0) return new org.joml.Vector3i(at.x(), at.y(), at.z());
        return new org.joml.Vector3i(at.x() - com.hypixel.hytale.server.core.util.FillerBlockUtil.unpackX(filler),
                at.y() - com.hypixel.hytale.server.core.util.FillerBlockUtil.unpackY(filler),
                at.z() - com.hypixel.hytale.server.core.util.FillerBlockUtil.unpackZ(filler));
    }
}
