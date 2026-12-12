package com.gtnewhorizons.angelica.client.font;

import com.gtnewhorizons.angelica.config.FontConfig;
import com.gtnewhorizons.angelica.glsm.GLSMTextures;
import com.gtnewhorizons.angelica.glsm.GLSMPrograms;
import com.gtnewhorizons.angelica.glsm.GLStateManager;
import com.gtnewhorizon.gtnhlib.bytebuf.MemoryUtilities;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;

/** Keeps the existing glyph layout, texture IDs, filtering, AA and all text metrics. */
public final class GlyphCoverage {
    private GlyphCoverage() {}
    private static final int TEXTURE_2D=3553, RGBA=6408, BGRA=32993, REV=33639;
    private static final int R8=33321, RED=6403, UBYTE=5121;
    private static volatile int location = -1;
    public interface Source { BufferedImage coverageRaster(int index); }
    private static final class Page {
        final Source source;
        final int index;
        Page(Source s, int i){ source=s; index=i; }
    }
    // IDs are small and dense in this backend. Publish a read-only table to avoid
    // map lookups and boxing on the text rendering path. Never store pixel data.
    private static volatile Page[] pages = new Page[256];
    private static Page page(int id) {
        Page[] p = pages;
        return id>0 && id<p.length ? p[id] : null;
    }
    private static synchronized void put(int id, Page value) {
        if (id<=0 || id>=65536 || (value==null && page(id)==null)) return;
        Page[] p=Arrays.copyOf(pages, Math.max(pages.length, Integer.highestOneBit(id)*2));
        p[id]=value;
        pages=p;
    }
    public static void forget(int texture){ put(texture,null); }

    public static int uniform(int program, CharSequence key) {
        if ("aaMode".contentEquals(key))
            location=GLSMPrograms.glGetUniformLocation(program,"u_GlyphCoverageR");
        return GLSMPrograms.glGetUniformLocation(program,key);
    }
    public static void select(int texture) {
        int loc=location;
        if (loc>=0) GLSMPrograms.glUniform1i(loc, page(texture)==null ? 0 : 1);
    }

    public static void upload(int target,int level,int internal,int w,int h,int border,
                              int format,int type,IntBuffer pixels, Source source,int index) {
        final int texture=GLSMTextures.getBoundTextureForServerState();
        forget(texture);
        boolean eligible=location>=0 && texture>0 && texture<65536 && target==TEXTURE_2D
            && level==0 && border==0 && internal==RGBA && format==BGRA && type==REV
            && w==1656 && h==1032 && FontConfig.customFontQuality==72 && FontConfig.fontAAMode!=0
            && "PingFangSC-Regular".equals(FontConfig.customFontNamePrimary)
            && GLStateManager.getRenderBackendName().startsWith("SDL GPU")
            && pixels!=null && pixels.remaining()==w*h;
        if (eligible) {
            final ByteBuffer coverage=MemoryUtilities.memAlloc(w*h);
            try {
                int k=pixels.position();
                for(int i=0;i<w*h;i++) {
                    int p=pixels.get(k+i);
                    // Accept only transparent black or a white glyph with 8-bit coverage.
                    if(p!=0 && ((p&0xffffff)!=0xffffff || (p>>>24)==0)) break;
                    coverage.put((byte)(p>>>24));
                }
                if (!coverage.hasRemaining()) {
                    coverage.flip();
                    GLSMTextures.glTexImage2D(target,0,R8,w,h,0,RED,UBYTE,coverage);
                    put(texture,new Page(source,index));
                    return;
                }
            } finally { MemoryUtilities.memFree(coverage); }
        }
        GLSMTextures.glTexImage2D(target,level,internal,w,h,border,format,type,pixels);
    }

    // The world pipeline with AA off and external label draws can bypass the
    // font shader. Restore the ordinary RGBA texture on its first such binding.
    public static void forOtherShader(int texture) {
        final Page p=page(texture);
        if (p==null || GLSMTextures.getBoundTextureForServerState()!=texture) return;
        final BufferedImage img=p.source.coverageRaster(p.index);
        if (img==null || page(texture)!=p) return;
        final int[] data=((DataBufferInt)img.getRaster().getDataBuffer()).getData();
        IntBuffer buf=MemoryUtilities.memAllocInt(data.length);
        try {
            buf.put(data);
            buf.flip();
            GLSMTextures.glTexImage2D(TEXTURE_2D,0,RGBA,img.getWidth(),img.getHeight(),0,BGRA,REV,buf);
            forget(texture);
        } finally {MemoryUtilities.memFree(buf);}
    }
}
