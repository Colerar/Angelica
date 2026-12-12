package com.gtnewhorizons.angelica.rendering.celeritas;

import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder.Vertex;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OreSurfaceTest {
    @Test
    void onlyOreSpritesGetAnOffset() {
        assertEquals(0, OreSurface.layer(null));
        assertEquals(0, OreSurface.layer("stone"));
        assertEquals(0, OreSurface.layer("other:materialicons/DULL/ore"));
        assertEquals(0, OreSurface.layer("gregtech:materialicons/DULL/block1"));
        for (String suffix : new String[]{"ore", "oreSmall"}) {
            String name = "gregtech:materialicons/CUSTOM/iron/" + suffix;
            assertEquals(1, OreSurface.layer(name));
            assertEquals(2, OreSurface.layer(name + "_OVERLAY"));
        }
    }

    @Test
    void displacementSurvivesVertexPackingOnBothSidesOfEachAxis() {
        for (int axis = 0; axis < 3; axis++) {
            for (int sign : new int[]{-1, 1}) {
                int[] normal = new int[3];
                normal[axis] = sign;
                for (float pos : new float[]{0, 1, 7, 8, 15, 16}) {
                    for (int layer = 0; layer <= 2; layer++) {
                        Vertex[] vertices = Vertex.uninitializedQuad();
                        for (Vertex v : vertices) {
                            v.x = v.y = v.z = pos;
                            v.u = 0.375f;
                            v.v = 0.5f;
                            v.color = 0x1234abcd;
                            v.light = 15;
                        }
                        OreSurface.shift(vertices, layer, normal[0], normal[1], normal[2]);
                        for (Vertex v : vertices) {
                            float[] xyz = {v.x, v.y, v.z};
                            for (int i = 0; i < 3; i++) {
                                assertEquals(normal[i] * layer * 32, Math.round((xyz[i] - pos) * 65536));
                            }
                            assertEquals(0.375f, v.u);
                            assertEquals(0.5f, v.v);
                            assertEquals(0x1234abcd, v.color);
                            assertEquals(15, v.light);
                        }
                    }
                }
            }
        }
    }
}
