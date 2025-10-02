package allTasks.first;

import java.util.Arrays;

public final class ExpChi2 {

    private ExpChi2() {
    }

    // межі інтервалів за квантілями (останній до +∞)
    static double[] quantileEdges(int m, double lambda) {
        double[] edges = new double[m + 1];
        edges[0] = 0.0;
        for (int k = 1; k < m; k++) {
            double p = k / (double) m;
            edges[k] = -Math.log(1.0 - p) / lambda;
        }
        edges[m] = Double.POSITIVE_INFINITY;
        return edges;
    }

    // частоти по межах [edges[i], edges[i+1))
    static int[] binCountsByEdges(double[] data, double[] edges) {
        int m = edges.length - 1;
        int[] counts = new int[m];
        for (double x : data) {
            int pos = Arrays.binarySearch(edges, x);
            int idx = (pos >= 0) ? Math.max(0, Math.min(pos, m - 1)) : (-pos - 2);
            if (idx < 0)
                idx = 0;
            if (idx >= m)
                idx = m - 1;
            counts[idx]++;
        }
        return counts;
    }

    // χ² при рівних очікуваннях E = n/m (бо бінові ймовірності рівні)
    static double chiSquareEqualExpected(int[] obs, int n, int m) {
        double E = n / (double) m;
        double s = 0.0;
        for (int c : obs) {
            double d = c - E;
            s += d * d / E;
        }
        return s; // df = m - 1 (параметр λ не оцінювали з даних)
    }

    static void printIntervals(double[] edges, int[] counts) {
        int m = counts.length;
        for (int i = 0; i < m; i++) {
            double L = edges[i], R = edges[i + 1];
            String left = Double.isInfinite(L) ? "-inf" : String.format("%7.4f", L);
            String right = Double.isInfinite(R) ? "+inf" : String.format("%7.4f", R);
            System.out.printf("[%s; %s): %d%n", left, right, counts[i]);
        }
    }

    /** Головний фасад: рахує й друкує таблицю інтервалів та χ²; повертає χ². */
    public static double runAndPrint(double[] sample, double lambda, int m) {
        double[] edges = quantileEdges(m, lambda);
        int[] counts = binCountsByEdges(sample, edges);

        System.out.println("\nІНТЕРВАЛИ ТА ЧАСТОТИ (рівноймовірні за квантілями):");
        printIntervals(edges, counts);

        double chi2 = chiSquareEqualExpected(counts, sample.length, m);
        int df = m - 1;
        System.out.printf("%nχ² = %.4f, df = %d, E = n/m = %.2f%n",
                chi2, df, sample.length / (double) m);
        return chi2;
    }
}
