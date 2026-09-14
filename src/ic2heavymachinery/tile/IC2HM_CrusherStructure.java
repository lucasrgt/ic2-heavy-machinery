package ic2heavymachinery.tile;

import net.minecraft.src.*;
import ic2heavymachinery.mod_IC2HeavyMachinery;
import ic2heavymachinery.IC2HM_IC2Ref;

/** Existing crusher construction contract, extracted without changing its cells or rotations. */
final class IC2HM_CrusherStructure {
    private final IC2HM_TileHeavyCrusher controller;
    IC2HM_CrusherStructure(IC2HM_TileHeavyCrusher controller) { this.controller=controller; }
    // Structure type constants
    private static final int TYPE_AIR = 0;
    private static final int TYPE_CONTROLLER = 1;
    private static final int TYPE_ADVANCED_MACHINE_BLOCK = 2;
    private static final int TYPE_MACHINE_BLOCK = 3;

    // 3x3x3 structure definition [y][z][x]
    // Controller at center of south face (y=1, z=2, x=1)
    private static final int[][][] STRUCTURE = {
        { // Layer 0 (bottom)
            {2, 3, 2},
            {3, 3, 3},
            {2, 3, 2},
        },
        { // Layer 1 (middle — controller level)
            {3, 3, 3},
            {3, 3, 3},
            {3, 1, 3},
        },
        { // Layer 2 (top)
            {2, 3, 2},
            {3, 3, 3},
            {2, 3, 2},
        },
    };

    // Port positions in structure space: {structX, structY, structZ, portType, ioMode}
    // portType: 1=energy, 0=item
    // ioMode: 0=input, 1=output (only used for item ports)
    private static final int[][] PORTS = {
        {1, 0, 1, 1, 0},  // bottom center — energy
        {1, 1, 0, 1, 0},  // north center — energy
        {0, 1, 1, 0, 1},  // west center — item OUTPUT
        {2, 1, 1, 0, 1},  // east center — item OUTPUT
        {1, 2, 1, 0, 0},  // top center — item INPUT
    };

    // Controller position in structure space
    private static final int CTRL_SX = 1, CTRL_SY = 1, CTRL_SZ = 2;

    // Rotation matrices for 4 facing directions
    private static final int[][] FACINGS = {
        { 1, 0, 0, 1},
        { 0, 1,-1, 0},
        {-1, 0, 0,-1},
        { 0,-1, 1, 0},
    };

    int formedRotation = -1;
    boolean wasFormed = false;

    public boolean checkStructure(World world, int cx, int cy, int cz) {
        int portBlockId = mod_IC2HeavyMachinery.heavyPort != null ? mod_IC2HeavyMachinery.heavyPort.blockID : -1;

        for (int f = 0; f < 4; f++) {
            boolean ok = true;
            for (int sy = 0; sy < STRUCTURE.length && ok; sy++) {
                for (int sz = 0; sz < STRUCTURE[sy].length && ok; sz++) {
                    for (int sx = 0; sx < STRUCTURE[sy][sz].length && ok; sx++) {
                        int expected = STRUCTURE[sy][sz][sx];
                        if (expected == TYPE_AIR) continue;
                        if (expected == TYPE_CONTROLLER) continue;

                        int relX = sx - CTRL_SX;
                        int relZ = sz - CTRL_SZ;
                        int wx = cx + relX * FACINGS[f][0] + relZ * FACINGS[f][2];
                        int wy = cy + (sy - CTRL_SY);
                        int wz = cz + relX * FACINGS[f][1] + relZ * FACINGS[f][3];
                        int blockId = world.getBlockId(wx, wy, wz);
                        int meta = world.getBlockMetadata(wx, wy, wz);

                        boolean match = false;
                        if (expected == TYPE_ADVANCED_MACHINE_BLOCK) {
                            match = (blockId == IC2HM_IC2Ref.blockMachine.blockID && meta == 12);
                        } else if (expected == TYPE_MACHINE_BLOCK) {
                            // Accept IC2 Machine Block (meta 0) OR already-placed port block
                            match = (blockId == IC2HM_IC2Ref.blockMachine.blockID && meta == 0)
                                 || (portBlockId != -1 && blockId == portBlockId);
                        }

                        if (!match) ok = false;
                    }
                }
            }
            if (ok) {
                boolean wasFormedBefore = wasFormed;
                controller.isFormed = true;
                formedRotation = f;
                if (!wasFormedBefore) {
                    applyPortBlocks(world, cx, cy, cz, f);
                    wasFormed = true;
                }
                return true;
            }
        }

        // Structure invalid — restore ports if they were placed
        if (wasFormed && formedRotation >= 0) {
            restorePortBlocks(world, cx, cy, cz, formedRotation);
            wasFormed = false;
        }
        controller.isFormed = false;
        formedRotation = -1;
        return false;
    }

    /** Convert structure-space port position to world coordinates */
    private int[] structToWorld(int sx, int sy, int sz, int cx, int cy, int cz, int rotation) {
        int relX = sx - CTRL_SX;
        int relZ = sz - CTRL_SZ;
        return new int[] {
            cx + relX * FACINGS[rotation][0] + relZ * FACINGS[rotation][2],
            cy + (sy - CTRL_SY),
            cz + relX * FACINGS[rotation][1] + relZ * FACINGS[rotation][3]
        };
    }

    /** Replace machine blocks at port positions with IC2HM_BlockHeavyPort + correct TE type */
    private void applyPortBlocks(World world, int cx, int cy, int cz, int rotation) {
        int portId = mod_IC2HeavyMachinery.heavyPort.blockID;
        for (int p = 0; p < PORTS.length; p++) {
            boolean isEnergy = PORTS[p][3] == 1;
            boolean isOutput = PORTS[p][4] == 1;
            int portMeta = isEnergy ? 0 : 1;
            int[] w = structToWorld(PORTS[p][0], PORTS[p][1], PORTS[p][2], cx, cy, cz, rotation);

            // Place port block with metadata + notify (creates default TE via getBlockEntity)
            world.setBlockAndMetadataWithNotify(w[0], w[1], w[2], portId, portMeta);

            // For energy ports, replace the default TE with an IEnergySink TE
            // For item ports, configure controller coords + I/O mode
            TileEntity te = world.getBlockTileEntity(w[0], w[1], w[2]);
            if (isEnergy) {
                // Remove the default item port TE and replace with energy port
                if (te != null) {
                    world.removeBlockTileEntity(w[0], w[1], w[2]);
                }
                IC2HM_TileEnergyPort ep = new IC2HM_TileEnergyPort();
                ep.setController(cx, cy, cz);
                world.setBlockTileEntity(w[0], w[1], w[2], ep);
            } else if (te instanceof IC2HM_TileHeavyPort) {
                ((IC2HM_TileHeavyPort) te).setController(cx, cy, cz);
                ((IC2HM_TileHeavyPort) te).setOutputMode(isOutput);
            }
        }
    }

    /** Restore port blocks back to IC2 Machine Block (meta 0) on deformation */
    private void restorePortBlocks(World world, int cx, int cy, int cz, int rotation) {
        int portBlockId = mod_IC2HeavyMachinery.heavyPort != null ? mod_IC2HeavyMachinery.heavyPort.blockID : -1;
        for (int p = 0; p < PORTS.length; p++) {
            int[] w = structToWorld(PORTS[p][0], PORTS[p][1], PORTS[p][2], cx, cy, cz, rotation);
            if (world.getBlockId(w[0], w[1], w[2]) == portBlockId) {
                // Clean up TE before replacing
                TileEntity te = world.getBlockTileEntity(w[0], w[1], w[2]);
                if (te instanceof IC2HM_TileEnergyPort) {
                    ((IC2HM_TileEnergyPort) te).onRemoved();
                } else if (te instanceof IC2HM_TileHeavyPort) {
                    ((IC2HM_TileHeavyPort) te).onRemoved();
                }
                world.setBlockWithNotify(w[0], w[1], w[2], IC2HM_IC2Ref.blockMachine.blockID);
                world.setBlockMetadata(w[0], w[1], w[2], 0);
            }
        }
    }


    void remove(World world,int x,int y,int z) {
        if(wasFormed && formedRotation>=0) restorePortBlocks(world,x,y,z,formedRotation);
        wasFormed=false;
    }
}
