package com.saedarm.thronedown;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

/**
 * The pixel-art look: the 3D scene renders into a small framebuffer (screen / pixelSize),
 * then gets blown up with nearest filtering and an ordered dither that cuts each channel to a few levels.
 * pixelSize 1 + dither off = plain full-res rendering, for when real Blender models go in.
 */
public final class Pixel implements Disposable {
    public int pixelSize = 4;          // 1 off, 2 fine, 3 classic, 4 chunky, 6 huge
    public boolean dither = true;
    public float levels = 12f;         // colour steps per channel
    private FrameBuffer fbo;
    private int fw, fh;
    private final ShaderProgram shader;

    static final String VERT = "attribute vec4 a_position; attribute vec4 a_color; attribute vec2 a_texCoord0;\n" +
            "uniform mat4 u_projTrans; varying vec4 v_color; varying vec2 v_uv;\n" +
            "void main(){ v_color=a_color; v_uv=a_texCoord0; gl_Position=u_projTrans*a_position; }";
    static final String FRAG = "#ifdef GL_ES\nprecision mediump float;\n#endif\n" +
            "varying vec4 v_color; varying vec2 v_uv; uniform sampler2D u_texture; uniform vec2 u_size; uniform float u_levels; uniform float u_dither;\n" +
            "float b2(vec2 a){ a=floor(a); return fract(dot(a, vec2(0.5, a.y*0.75))); }\n" +
            "float b4(vec2 a){ return b2(0.5*a)*0.25 + b2(a); }\n" +
            "void main(){ vec4 c=texture2D(u_texture, v_uv); vec2 px=floor(v_uv*u_size);\n" +
            "  float d=(b4(px)-0.5)*u_dither;\n" +
            "  vec3 q=floor(c.rgb*u_levels + d + 0.5)/u_levels;\n" +
            "  gl_FragColor=vec4(q,1.0)*v_color; }";

    public Pixel() {
        ShaderProgram.pedantic = false;
        shader = new ShaderProgram(VERT, FRAG);
        if (!shader.isCompiled()) Gdx.app.error("Pixel", shader.getLog());
    }

    /** Bind the low-res target. Call end() then draw(). */
    public void begin() {
        int w = Math.max(64, Gdx.graphics.getBackBufferWidth() / pixelSize), h = Math.max(36, Gdx.graphics.getBackBufferHeight() / pixelSize);
        if (fbo == null || w != fw || h != fh) {
            if (fbo != null) fbo.dispose();
            fw = w; fh = h;
            fbo = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, true);
            fbo.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        fbo.begin();
    }
    public void end() { fbo.end(); }
    public Texture texture() { return fbo == null ? null : fbo.getColorBufferTexture(); }
    public int width() { return fw; }
    public int height() { return fh; }

    /** Blow the low-res frame up to the whole back buffer. batch must use a screen-pixel projection. */
    public void draw(SpriteBatch batch, float shakeX, float shakeY) {
        int bw = Gdx.graphics.getBackBufferWidth(), bh = Gdx.graphics.getBackBufferHeight();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, bw, bh);
        batch.setShader(shader);
        batch.setColor(1, 1, 1, 1);
        batch.begin();
        shader.setUniformf("u_size", fw, fh);
        shader.setUniformf("u_levels", dither ? levels : 64f);
        shader.setUniformf("u_dither", dither ? 1f : 0f);
        Texture t = fbo.getColorBufferTexture();
        float sx = shakeX * pixelSize, sy = shakeY * pixelSize;
        batch.draw(t, sx - pixelSize, sy - pixelSize, bw + pixelSize * 2, bh + pixelSize * 2, 0, 0, fw, fh, false, true);
        batch.end();
        batch.setShader(null);
    }

    @Override public void dispose() { if (fbo != null) fbo.dispose(); shader.dispose(); }
}
