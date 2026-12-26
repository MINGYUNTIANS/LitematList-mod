//#if MC >= 12110 && MC < 260200
package com.litematlist.preview;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.OutlineBufferSource;
//#endif
//#if MC == 12110
import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 12111 && MC < 260200
//$$ import net.minecraft.client.renderer.rendertype.RenderType;
//#endif
//#if MC >= 12110 && MC < 260200

public class DummyOutlineVertexConsumerProvider extends OutlineBufferSource {

    @Override
    public VertexConsumer getBuffer(RenderType layer) {
        return DummyVertexConsumerProvider.DUMMY_VERTEX_CONSUMER;
    }
}
//#endif
