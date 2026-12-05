package aidetectimage.hungtruong.risk;

import java.util.Arrays;

public final class PolygonMath {

    public static final double MIN_BOX_FILL = 0.35;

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

    public static double[][] fitToBox(double[][] polygon, double[] box) {
        double[][] poly = clamp(polygon);
        if (box == null || box.length != 4) {
            return poly;
        }
        double x1 = clamp01(Math.min(box[0], box[2]));
        double y1 = clamp01(Math.min(box[1], box[3]));
        double x2 = clamp01(Math.max(box[0], box[2]));
        double y2 = clamp01(Math.max(box[1], box[3]));
        if (!(x2 > x1) || !(y2 > y1)) {
            return poly;
        }
        double boxArea = (x2 - x1) * (y2 - y1) * 100;
        if (poly.length >= 3) {
            double[][] inside = new double[poly.length][];
            for (int i = 0; i < poly.length; i++) {
                inside[i] = new double[] {
                        Math.min(x2, Math.max(x1, poly[i][0])), Math.min(y2, Math.max(y1, poly[i][1]))};
            }
            if (areaPercent(inside) >= MIN_BOX_FILL * boxArea) {
                return inside;
            }
        }
        return new double[][] {{x1, y1}, {x2, y1}, {x2, y2}, {x1, y2}};
    }

    public static double clamp01(double v) {
        return Math.min(1, Math.max(0, v));
    }
}
