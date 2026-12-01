package aidetectimage.hungtruong.risk;

import java.util.Arrays;

public final class PolygonMath {

    private PolygonMath() {
    }

    public static double[][] clamp(double[][] polygon) {
        if (polygon == null) {
            return new double[0][];
        }
        double[][] out = new double[polygon.length][];
        int n = 0;
        for (double[] p : polygon) {
            if (p == null || p.length < 2 || !Double.isFinite(p[0]) || !Double.isFinite(p[1])) {
                continue;
            }
            out[n++] = new double[] {clamp01(p[0]), clamp01(p[1])};
        }
        return Arrays.copyOf(out, n);
    }

    public static double areaPercent(double[][] polygon) {
        if (polygon.length < 3) {
            return 0;
        }
        double s = 0;
        for (int i = 0; i < polygon.length; i++) {
            double[] a = polygon[i];
            double[] b = polygon[(i + 1) % polygon.length];
            s += a[0] * b[1] - b[0] * a[1];
        }
        return Math.abs(s) / 2 * 100;
    }

    public static double clamp01(double v) {
        return Math.min(1, Math.max(0, v));
    }
}
