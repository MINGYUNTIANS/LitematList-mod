//#if MC >= 12110 && MC < 260200
package com.litematlist.preview;

//#endif
//#if MC == 12110 || MC == 260102
import com.mojang.blaze3d.vertex.BufferBuilder;
//#endif
//#if MC >= 12110 && MC < 260200
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.objects.Object2ObjectSortedMaps;

import net.minecraft.client.renderer.MultiBufferSource;
//#endif
//#if MC == 12110
import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 12111 && MC < 260200
//$$ import net.minecraft.client.renderer.rendertype.RenderType;
//#endif
//#if MC >= 12110 && MC < 260200

public class DummyVertexConsumerProvider extends MultiBufferSource.BufferSource {

    public static final VertexConsumer DUMMY_VERTEX_CONSUMER =
            new VertexConsumer() {
                @Override
                public VertexConsumer addVertex(float x, float y, float z) {
                    return this;
                }

                @Override
                public VertexConsumer setColor(int red, int green, int blue, int alpha) {
                    return this;
                }

                @Override
//#endif
//#if MC == 12111
                //$$ public VertexConsumer setColor(int argb) {
//#elseif MC == 260102
                //$$ public VertexConsumer setColor(int i) {
//#endif
//#if MC >= 12111 && MC < 260200
                    //$$ return this;
                //$$ }
//$$
                //$$ @Override
//#endif
//#if MC >= 12110 && MC < 260200
                public VertexConsumer setUv(float u, float v) {
                    return this;
                }

                @Override
                public VertexConsumer setUv1(int u, int v) {
                    return this;
                }

                @Override
                public VertexConsumer setUv2(int u, int v) {
                    return this;
                }

                @Override
                public VertexConsumer setNormal(float x, float y, float z) {
                    return this;
//#endif
//#if MC >= 12111 && MC < 260200
                //$$ }
//$$
//#endif
//#if MC == 12111
                //$$ // 1.21.11 新增的抽象方法
                //$$ @Override
                //$$ public VertexConsumer setLineWidth(float width) {
//#elseif MC == 260102
                //$$ @Override
                //$$ public VertexConsumer setLineWidth(float f) {
//#endif
//#if MC >= 12111 && MC < 260200
                    //$$ return this;
//#endif
//#if MC >= 12110 && MC < 260200
                }
            };
    public static final ByteBufferBuilder EMPTY_BUFFER_ALLOCATOR =
            ByteBufferBuilder.exactlySized(8);

    public DummyVertexConsumerProvider() {
        super(EMPTY_BUFFER_ALLOCATOR, Object2ObjectSortedMaps.emptyMap());
    }

    @Override
    public VertexConsumer getBuffer(RenderType layer) {
        return DUMMY_VERTEX_CONSUMER;
//#endif
//#if MC == 12110 || MC == 260102
    }

    @Override
    protected void endBatch(RenderType layer, BufferBuilder builder) {
        lastSharedType = null;
//#endif
//#if MC >= 12110 && MC < 260200
    }
}
//#endif
