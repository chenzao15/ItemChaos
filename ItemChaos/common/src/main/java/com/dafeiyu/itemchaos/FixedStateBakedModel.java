package com.dafeiyu.itemchaos;

import java.util.List;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders a donor model against the donor's own state.
 *
 * <p>Multipart and other state-conditioned models resolve properties of the state they are
 * drawn with. Handing them the real (untouched) block state would query properties that block
 * does not have, e.g. {@code north} on bedrock, which crashed chunk building. This wrapper keeps
 * the real state for all gameplay logic but always forwards the donor state to the model.</p>
 */
public final class FixedStateBakedModel implements BakedModel {
    private final BakedModel delegate;
    private final BlockState donorState;

    public FixedStateBakedModel(BakedModel delegate, BlockState donorState) {
        this.delegate = delegate;
        this.donorState = donorState;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random) {
        return delegate.getQuads(donorState, face, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return delegate.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return delegate.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return delegate.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return delegate.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return delegate.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return delegate.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return delegate.getOverrides();
    }
}
