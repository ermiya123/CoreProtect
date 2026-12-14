package net.coreprotect.consumer.process;

import net.coreprotect.database.ConsumerWriteBatch;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;

import net.coreprotect.database.logger.BlockPlaceLogger;
import net.coreprotect.database.logger.SkullPlaceLogger;
import net.coreprotect.utility.BlockUtils;
import net.coreprotect.utility.EntityUtils;
import net.coreprotect.utility.MaterialUtils;

class BlockPlaceProcess {

    static void process(ConsumerWriteBatch preparedStmt, ConsumerWriteBatch preparedStmtSkulls, int batchCount, Material blockType, int blockData, Material replaceType, int replaceData, int forceData, String user, Object object, String newBlockData, String replacedBlockData) {
        process(preparedStmt, preparedStmtSkulls, batchCount, blockType, blockData, replaceType, replaceData, forceData, user, object, newBlockData, replacedBlockData, null);
    }

    static void process(ConsumerWriteBatch preparedStmt, ConsumerWriteBatch preparedStmtSkulls, int batchCount, Material blockType, int blockData, Material replaceType, int replaceData, int forceData, String user, Object object, String newBlockData, String replacedBlockData, Object detail) {
        String deferredArtName = detail instanceof String ? (String) detail : null;
        if (object instanceof BlockState) {
            BlockState block = (BlockState) object;
            if (blockType == Material.SPAWNER && blockData < 0 && block instanceof CreatureSpawner) {
                blockData = EntityUtils.getSpawnerType(((CreatureSpawner) block).getSpawnedType());
            }
            else if (blockType == Material.PAINTING && blockData < 0) {
                if (deferredArtName != null && !deferredArtName.isEmpty()) {
                    int resolvedArtId = MaterialUtils.getArtId(deferredArtName, true);
                    blockData = resolvedArtId > 0 ? resolvedArtId : 0;
                }
                else {
                    blockData = 0;
                }
            }
            boolean matchingMaterial = blockType == null || blockType == block.getType();
            List<Object> meta = matchingMaterial ? BlockUtils.processMeta(block) : null;
            if (detail instanceof net.coreprotect.slimefun.SlimefunBlockIdentity) {
                if (!matchingMaterial) throw new IllegalStateException("Cannot persist Slimefun placement with a mismatching block type");
                meta = meta == null ? new ArrayList<>() : new ArrayList<>(meta);
                Object identity = ((net.coreprotect.slimefun.SlimefunBlockIdentity) detail).metadataEntry();
                meta.add(identity);
                byte[] encoded = net.coreprotect.database.statement.BlockStatement.serializeMetadata(meta);
                List<Object> decoded = net.coreprotect.database.statement.BlockStatement.deserializeMetadata(encoded);
                if (decoded == null || decoded.stream().filter(net.coreprotect.slimefun.SlimefunBlockIdentity::isMetadataEntry).count() != 1) {
                    throw new IllegalStateException("Cannot persist Slimefun placement identity");
                }
                Object restored = decoded.stream().filter(net.coreprotect.slimefun.SlimefunBlockIdentity::isMetadataEntry).findFirst().get();
                if (!Arrays.equals(net.coreprotect.utility.serialize.BlockMetaCodec.encode(List.of(identity)), net.coreprotect.utility.serialize.BlockMetaCodec.encode(List.of(restored)))) {
                    throw new IllegalStateException("Slimefun placement identity changed during serialization");
                }
            }
            if (matchingMaterial && BlockUtils.isSkull(blockType)) {
                SkullPlaceLogger.log(preparedStmt, preparedStmtSkulls, batchCount, user, block, blockType, replaceType, replaceData, meta, newBlockData, replacedBlockData);
            }
            else {
                BlockPlaceLogger.log(preparedStmt, batchCount, user, block, replaceType, replaceData, blockType, blockData, forceData == 1, meta, newBlockData, replacedBlockData);
            }
        }
    }
}
