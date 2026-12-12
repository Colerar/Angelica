package com.gtnewhorizons.angelica.rendering.celeritas;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder.Vertex;

/** Keep stone, tinted ore and its detail on distinct depth planes in terrain meshes only. */
final class OreSurface {
    static final float STEP=1.0f/2048.0f;
    private static final java.util.Set<String> TRACE=Boolean.getBoolean("local.oreSurface.trace")
        ? java.util.concurrent.ConcurrentHashMap.newKeySet() : null;
    private static final boolean DISABLED=Boolean.getBoolean("local.oreSurface.disable");

    static boolean ore(Object block) {
        if (DISABLED || block==null) return false;
        String type=block.getClass().getName();
        return type.equals("bartworks.system.material.BWMetaGeneratedOres") ||
               type.equals("gregtech.common.blocks.GTBlockOre");
    }

    static int layer(String name) {
        if (name==null || !name.startsWith("gregtech:materialicons/")) return 0;
        if (name.endsWith("/ore") || name.endsWith("/oreSmall")) return 1;
        if (name.endsWith("/ore_OVERLAY") || name.endsWith("/oreSmall_OVERLAY")) return 2;
        return 0;
    }

    static void adjust(boolean ore, TextureAtlasSprite sprite, ModelQuadFacing face, Vertex[] vertices) {
        if (!ore || sprite==null || face==ModelQuadFacing.UNASSIGNED) return;
        String name=sprite.getIconName();
        int index=layer(name);
        if (TRACE!=null && name!=null && TRACE.add(name)) {
            System.out.println("[OreSurface] "+name+" layer="+index);
        }
        if(index==0)return;
        shift(vertices,index,face.getStepX(),face.getStepY(),face.getStepZ());
    }

    static void shift(Vertex[] vertices, int index, int sx, int sy, int sz) {
        float d=index*STEP;
        for(int i=0;i<4;i++) {
            Vertex v=vertices[i];
            v.x+=sx*d; v.y+=sy*d; v.z+=sz*d;
        }
    }
}
