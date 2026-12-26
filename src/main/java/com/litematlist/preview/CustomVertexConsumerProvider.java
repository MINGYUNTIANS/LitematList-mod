//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
package com.litematlist.preview;

//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.pipeline.RenderTarget;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.systems.RenderPass;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.vertex.BufferBuilder;
//#endif
//#if MC >= 12101 && MC < 12106
//$$ import com.mojang.blaze3d.vertex.BufferUploader;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import com.mojang.blaze3d.vertex.VertexFormat;
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102

import net.minecraft.client.renderer.MultiBufferSource;
//#endif
//#if MC >= 12101 && MC < 12111
import net.minecraft.client.renderer.RenderType;

//#elseif MC == 260102
//$$ import net.minecraft.client.renderer.rendertype.RenderSetup;
//$$ import net.minecraft.client.renderer.rendertype.RenderType;
//$$
//$$ import org.joml.Matrix4fStack;
//#endif
//#if MC == 12110 || MC == 260102
import org.joml.Vector3f;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import org.joml.Vector4f;

//#endif
//#if MC == 260102
//$$ import java.util.Map;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
import java.util.OptionalDouble;
import java.util.OptionalInt;
//#endif
//#if MC == 260102
//$$ import java.util.function.Consumer;
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102

//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
public class CustomVertexConsumerProvider extends MultiBufferSource.BufferSource {

//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
    private RenderTarget framebuffer;

    protected CustomVertexConsumerProvider(MultiBufferSource.BufferSource delegate) {
//#elseif MC >= 12101 && MC < 12106
    //$$ private final RenderTarget framebuffer;
//$$
    //$$ protected CustomVertexConsumerProvider(
            //$$ MultiBufferSource.BufferSource delegate, RenderTarget framebuffer) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
        super(delegate.sharedBuffer, delegate.fixedBuffers);
//#endif
//#if MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
    }

    public void setFramebuffer(RenderTarget framebuffer) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
        this.framebuffer = framebuffer;
    }

    @Override
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12110
    protected void endBatch(RenderType layer, BufferBuilder builder) {
//#endif
//#if MC >= 12101 && MC < 12106
        //$$ MeshData builtBuffer = builder.build();
        //$$ if (builtBuffer != null) {
//#elseif MC == 260102
    //$$ protected void endBatch(RenderType renderType, BufferBuilder builder) {
//#endif
//#if MC == 12110 || MC == 260102
        if (framebuffer == null) {
            return;
        }
//#endif
//#if MC == 12110
        MeshData buffer = builder.build();
        if (buffer != null) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12110
            if (layer.sortOnUpload()) {
                ByteBufferBuilder bufferAllocator =
                        fixedBuffers.getOrDefault(layer, this.sharedBuffer);
//#endif
//#if MC == 12110
                buffer.sortQuads(bufferAllocator, RenderSystem.getProjectionType().vertexSorting());
//#elseif MC == 12101
                //$$ builtBuffer.sortQuads(bufferAllocator, RenderSystem.getVertexSorting());
//#elseif MC == 12104
                //$$ builtBuffer.sortQuads(
                        //$$ bufferAllocator, RenderSystem.getProjectionType().vertexSorting());
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12110
            }

            layer.setupRenderState();
//#endif
//#if MC >= 12101 && MC < 12106
            //$$ framebuffer.bindWrite(true);
            //$$ BufferUploader.drawWithShader(builtBuffer);
//#elseif MC == 260102
        //$$ MeshData meshData = builder.build();
        //$$ if (meshData != null) {
            //$$ if (renderType.sortOnUpload()) {
                //$$ ByteBufferBuilder byteBufferBuilder =
                        //$$ fixedBuffers.getOrDefault(renderType, sharedBuffer);
                //$$ meshData.sortQuads(
                        //$$ byteBufferBuilder, RenderSystem.getProjectionType().vertexSorting());
            //$$ }
//$$
            //$$ Matrix4fStack matrix4fStack = RenderSystem.getModelViewStack();
            //$$ Consumer<Matrix4fStack> consumer = renderType.state.layeringTransform.getModifier();
            //$$ if (consumer != null) {
                //$$ matrix4fStack.pushMatrix();
                //$$ consumer.accept(matrix4fStack);
            //$$ }
//$$
//#endif
//#if MC == 12110 || MC == 260102
            GpuBufferSlice gpuBufferSlice =
                    RenderSystem.getDynamicUniforms()
                            .writeTransform(
                                    RenderSystem.getModelViewMatrix(),
                                    new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                                    new Vector3f(),
//#endif
//#if MC == 12110
                                    RenderSystem.getTextureMatrix(),
                                    RenderSystem.getShaderLineWidth());
//#elseif MC == 260102
                                    //$$ renderType.state.textureTransform.getMatrix());
            //$$ Map<String, RenderSetup.TextureAndSampler> map = renderType.state.getTextures();
            //$$ MeshData var6 = meshData;
//$$
//#endif
//#if MC == 12110 || MC == 260102
            try {
                GpuBuffer gpuBuffer =
//#endif
//#if MC == 12110
                        layer.pipeline()
//#elseif MC == 260102
                        //$$ renderType
                                //$$ .state
                                //$$ .pipeline
//#endif
//#if MC == 12110 || MC == 260102
                                .getVertexFormat()
//#endif
//#if MC == 12110
                                .uploadImmediateVertexBuffer(buffer.vertexBuffer());
//#elseif MC == 260102
                                //$$ .uploadImmediateVertexBuffer(meshData.vertexBuffer());
//#endif
//#if MC == 12110 || MC == 260102
                GpuBuffer gpuBuffer2;
                VertexFormat.IndexType indexType;
//#endif
//#if MC == 12110
                if (buffer.indexBuffer() == null) {
                    RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer =
                            RenderSystem.getSequentialBuffer(buffer.drawState().mode());
                    gpuBuffer2 = shapeIndexBuffer.getBuffer(buffer.drawState().indexCount());
                    indexType = shapeIndexBuffer.type();
                } else {
//#elseif MC == 260102
                //$$ if (meshData.indexBuffer() == null) {
                    //$$ RenderSystem.AutoStorageIndexBuffer autoStorageIndexBuffer =
                            //$$ RenderSystem.getSequentialBuffer(meshData.drawState().mode());
//#endif
//#if MC == 12110 || MC == 260102
                    gpuBuffer2 =
//#endif
//#if MC == 12110
                            layer.pipeline()
//#elseif MC == 260102
                            //$$ autoStorageIndexBuffer.getBuffer(meshData.drawState().indexCount());
                    //$$ indexType = autoStorageIndexBuffer.type();
                //$$ } else {
                    //$$ gpuBuffer2 =
                            //$$ renderType
                                    //$$ .state
                                    //$$ .pipeline
//#endif
//#if MC == 12110 || MC == 260102
                                    .getVertexFormat()
//#endif
//#if MC == 12110
                                    .uploadImmediateIndexBuffer(buffer.indexBuffer());
                    indexType = buffer.drawState().indexType();
                }

//#elseif MC == 260102
                                    //$$ .uploadImmediateIndexBuffer(meshData.indexBuffer());
                    //$$ indexType = meshData.drawState().indexType();
                //$$ }
//$$
                //$$ RenderTarget renderTarget = framebuffer;
//#endif
//#if MC == 12110 || MC == 260102
                GpuTextureView gpuTextureView =
                        RenderSystem.outputColorTextureOverride != null
                                ? RenderSystem.outputColorTextureOverride
//#endif
//#if MC == 12110
                                : framebuffer.getColorTextureView();
//#elseif MC == 260102
                                //$$ : renderTarget.getColorTextureView();
//#endif
//#if MC == 12110 || MC == 260102
                GpuTextureView gpuTextureView2 =
//#endif
//#if MC == 12110
                        framebuffer.useDepth
//#elseif MC == 260102
                        //$$ renderTarget.useDepth
//#endif
//#if MC == 12110 || MC == 260102
                                ? (RenderSystem.outputDepthTextureOverride != null
                                        ? RenderSystem.outputDepthTextureOverride
//#endif
//#if MC == 12110
                                        : framebuffer.getDepthTextureView())
//#elseif MC == 260102
                                        //$$ : renderTarget.getDepthTextureView())
//#endif
//#if MC == 12110 || MC == 260102
                                : null;

                try (RenderPass renderPass =
                        RenderSystem.getDevice()
                                .createCommandEncoder()
                                .createRenderPass(
                                        () -> "Immediate draw for SchematicPreview",
                                        gpuTextureView,
                                        OptionalInt.empty(),
                                        gpuTextureView2,
                                        OptionalDouble.empty())) {
//#endif
//#if MC == 12110
                    renderPass.setPipeline(layer.pipeline());
//#elseif MC == 260102
                    //$$ renderPass.setPipeline(renderType.state.pipeline);
//#endif
//#if MC == 12110 || MC == 260102
                    ScissorState scissorState = RenderSystem.getScissorStateForRenderTypeDraws();
                    if (scissorState.enabled()) {
                        renderPass.enableScissor(
                                scissorState.x(),
                                scissorState.y(),
                                scissorState.width(),
                                scissorState.height());
                    }

                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                    renderPass.setVertexBuffer(0, gpuBuffer);

//#endif
//#if MC == 12110
                    for (int i = 0; i < 12; i++) {
                        GpuTextureView gpuTextureView3 = RenderSystem.getShaderTexture(i);
                        if (gpuTextureView3 != null) {
                            renderPass.bindSampler("Sampler" + i, gpuTextureView3);
                        }
//#elseif MC == 260102
                    //$$ for (Map.Entry<String, RenderSetup.TextureAndSampler> entry : map.entrySet()) {
                        //$$ renderPass.bindTexture(
                                //$$ entry.getKey(),
                                //$$ entry.getValue().textureView(),
                                //$$ entry.getValue().sampler());
//#endif
//#if MC == 12110 || MC == 260102
                    }

                    renderPass.setIndexBuffer(gpuBuffer2, indexType);
//#endif
//#if MC == 12110
                    renderPass.drawIndexed(0, 0, buffer.drawState().indexCount(), 1);
                }
            } catch (Throwable var17) {
                try {
                    buffer.close();
                } catch (Throwable var14) {
                    var17.addSuppressed(var14);
                }

                throw var17;
            }

            buffer.close();

//#endif
//#if MC == 12101 || MC == 12104 || MC == 12110
            layer.clearRenderState();
        }

        if (layer.equals(lastSharedType)) {
//#elseif MC >= 12106 && MC < 12110
    //$$ protected void endBatch(RenderType renderLayer, BufferBuilder builder) {
        //$$ if (framebuffer == null) {
            //$$ return;
        //$$ }
        //$$ MeshData buffer = builder.build();
        //$$ if (buffer != null) {
            //$$ if (renderLayer instanceof RenderType.CompositeRenderType layer) {
                //$$ if (layer.sortOnUpload()) {
                    //$$ ByteBufferBuilder bufferAllocator =
                            //$$ fixedBuffers.getOrDefault(layer, this.sharedBuffer);
                    //$$ buffer.sortQuads(
                            //$$ bufferAllocator, RenderSystem.getProjectionType().vertexSorting());
                //$$ }
//$$
                //$$ layer.setupRenderState();
                //$$ GpuBufferSlice gpuBufferSlice =
                        //$$ RenderSystem.getDynamicUniforms()
                                //$$ .writeTransform(
                                        //$$ RenderSystem.getModelViewMatrix(),
                                        //$$ new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                                        //$$ RenderSystem.getModelOffset(),
                                        //$$ RenderSystem.getTextureMatrix(),
                                        //$$ RenderSystem.getShaderLineWidth());
//$$
                //$$ try {
                    //$$ GpuBuffer gpuBuffer =
                            //$$ layer.format().uploadImmediateVertexBuffer(buffer.vertexBuffer());
                    //$$ GpuBuffer gpuBuffer2;
                    //$$ VertexFormat.IndexType indexType;
                    //$$ if (buffer.indexBuffer() == null) {
                        //$$ RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer =
                                //$$ RenderSystem.getSequentialBuffer(buffer.drawState().mode());
                        //$$ gpuBuffer2 = shapeIndexBuffer.getBuffer(buffer.drawState().indexCount());
                        //$$ indexType = shapeIndexBuffer.type();
                    //$$ } else {
                        //$$ gpuBuffer2 =
                                //$$ layer.format().uploadImmediateIndexBuffer(buffer.indexBuffer());
                        //$$ indexType = buffer.drawState().indexType();
                    //$$ }
//$$
                    //$$ GpuTextureView gpuTextureView =
                            //$$ RenderSystem.outputColorTextureOverride != null
                                    //$$ ? RenderSystem.outputColorTextureOverride
                                    //$$ : framebuffer.getColorTextureView();
                    //$$ GpuTextureView gpuTextureView2 =
                            //$$ framebuffer.useDepth
                                    //$$ ? (RenderSystem.outputDepthTextureOverride != null
                                            //$$ ? RenderSystem.outputDepthTextureOverride
                                            //$$ : framebuffer.getDepthTextureView())
                                    //$$ : null;
//$$
                    //$$ try (RenderPass renderPass =
                            //$$ RenderSystem.getDevice()
                                    //$$ .createCommandEncoder()
                                    //$$ .createRenderPass(
                                            //$$ () -> "Immediate draw for SchematicPreview",
                                            //$$ gpuTextureView,
                                            //$$ OptionalInt.empty(),
                                            //$$ gpuTextureView2,
                                            //$$ OptionalDouble.empty())) {
                        //$$ renderPass.setPipeline(layer.renderPipeline);
                        //$$ ScissorState scissorState =
                                //$$ RenderSystem.getScissorStateForRenderTypeDraws();
                        //$$ if (scissorState.enabled()) {
                            //$$ renderPass.enableScissor(
                                    //$$ scissorState.x(),
                                    //$$ scissorState.y(),
                                    //$$ scissorState.width(),
                                    //$$ scissorState.height());
                        //$$ }
//$$
                        //$$ RenderSystem.bindDefaultUniforms(renderPass);
                        //$$ renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                        //$$ renderPass.setVertexBuffer(0, gpuBuffer);
//$$
                        //$$ for (int i = 0; i < 12; i++) {
                            //$$ GpuTextureView gpuTextureView3 = RenderSystem.getShaderTexture(i);
                            //$$ if (gpuTextureView3 != null) {
                                //$$ renderPass.bindSampler("Sampler" + i, gpuTextureView3);
                            //$$ }
                        //$$ }
//$$
                        //$$ renderPass.setIndexBuffer(gpuBuffer2, indexType);
                        //$$ renderPass.drawIndexed(0, 0, buffer.drawState().indexCount(), 1);
                    //$$ }
                //$$ } catch (Throwable var17) {
//#elseif MC == 260102
                    //$$ renderPass.drawIndexed(0, 0, meshData.drawState().indexCount(), 1);
                //$$ }
            //$$ } catch (Throwable var20) {
                //$$ if (meshData != null) {
//#endif
//#if MC == 12106 || MC == 12108 || MC == 260102
                    //$$ try {
//#endif
//#if MC >= 12106 && MC < 12110
                        //$$ buffer.close();
                    //$$ } catch (Throwable var14) {
                        //$$ var17.addSuppressed(var14);
                    //$$ }
//$$
                    //$$ throw var17;
                //$$ }
//$$
                //$$ buffer.close();
//$$
                //$$ layer.clearRenderState();
            //$$ } else {
                //$$ buffer.close();
            //$$ }
        //$$ }
//$$
        //$$ if (renderLayer.equals(lastSharedType)) {
//#elseif MC == 260102
                        //$$ var6.close();
                    //$$ } catch (Throwable var17) {
                        //$$ var20.addSuppressed(var17);
                    //$$ }
                //$$ }
//$$
                //$$ throw var20;
            //$$ }
//$$
            //$$ if (meshData != null) {
                //$$ meshData.close();
            //$$ }
//$$
            //$$ if (consumer != null) {
                //$$ matrix4fStack.popMatrix();
            //$$ }
        //$$ }
//$$
        //$$ if (renderType.equals(lastSharedType)) {
//#endif
//#if MC == 12101 || MC == 12104 || MC == 12106 || MC == 12108 || MC == 12110 || MC == 260102
            lastSharedType = null;
        }
    }
}
//#endif
