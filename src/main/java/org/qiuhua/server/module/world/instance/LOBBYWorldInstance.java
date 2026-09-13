package org.qiuhua.server.module.world.instance;

import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.block.Block;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.module.world.config.WorldConfigData;

import java.util.UUID;

public class LOBBYWorldInstance extends AbstractWorldInstance {

    public LOBBYWorldInstance(WorldConfigData worldConfigData) {
        super(worldConfigData, UUID.randomUUID());
        //这里是默认的加载器 空区块全部默认加载超平坦
        setGenerator(unit -> {
            Point start = unit.absoluteStart();
            unit.modifier().fillHeight(start.blockY(), 16, Block.BEDROCK);
            unit.modifier().fillHeight(16, 46, Block.WATER);
        });
    }




}
