package dev.horek.client.world;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Прозрачные четырёхугольники мира в буфер стандартного слоя игры. */
final class Geo {
    private final VertexConsumer buffer;
    /** Дублировать грань с обратной стороны, если слой отсекает задние грани. */
    private final boolean doubleSided;
    private final float[] x = new float[4];
    private final float[] y = new float[4];
    private final float[] z = new float[4];
    private final int[] color = new int[4];
    private Matrix4f matrix;
    private int count;

    Geo(VertexConsumer buffer, boolean doubleSided) {
        this.buffer = buffer;
        this.doubleSided = doubleSided;
    }

    void vertex(Matrix4f m, double vx, double vy, double vz, int argb) {
        matrix = m;
        x[count] = (float) vx;
        y[count] = (float) vy;
        z[count] = (float) vz;
        color[count] = argb;
        if (++count < 4) return;
        count = 0;
        for (int i = 0; i < 4; i++) emit(i);
        if (doubleSided) {
            for (int i = 3; i >= 0; i--) emit(i);
        }
    }

    private void emit(int i) {
        buffer.vertex(matrix, x[i], y[i], z[i]).color(color[i]);
    }

    /** Кольцо в горизонтальной плоскости с градиентом от внутреннего края к внешнему. */
    void ring(Matrix4f m, double cx, double cy, double cz, double inner, double outer, int innerColor, int outerColor) {
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments, b = Math.PI * 2 * (i + 1) / segments;
            vertex(m, cx + Math.cos(a) * inner, cy, cz + Math.sin(a) * inner, innerColor);
            vertex(m, cx + Math.cos(a) * outer, cy, cz + Math.sin(a) * outer, outerColor);
            vertex(m, cx + Math.cos(b) * outer, cy, cz + Math.sin(b) * outer, outerColor);
            vertex(m, cx + Math.cos(b) * inner, cy, cz + Math.sin(b) * inner, innerColor);
        }
    }
}
