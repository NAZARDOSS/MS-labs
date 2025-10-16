package allTasks.extratask;

import allTasks.common.HistogramImage;
import org.apache.commons.math3.distribution.NormalDistribution;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;

public class SortTimeStudy {

    static final int N = 1_000_000;
    static final int REPS = 20;
    static final int HIST_BINS = 10;
    static final long SEED = 123L;

    static final double A = 2.0;
    static final double SIGMA = 1.5;
    static final double LAMBDA = 1.0;

    static final class Item {
        double key;
        int payload;
    }

    static void fillUniform(Random r, Item[] a) {
        for (int i = 0; i < a.length; i++)
            a[i].key = r.nextDouble();
    }

    static void fillNormal(Random r, Item[] a) {
        for (int i = 0; i < a.length; i++) {
            // полярний Бокс–Мюллер: Z ~ N(0,1)
            double u, v, s;
            do {
                u = 2.0 * r.nextDouble() - 1.0;
                v = 2.0 * r.nextDouble() - 1.0;
                s = u * u + v * v;
            } while (s <= 0.0 || s >= 1.0);
            double z = u * Math.sqrt(-2.0 * Math.log(s) / s);
            a[i].key = A + SIGMA * z; // X = a + σZ
        }
    }

    static void fillExponential(Random r, Item[] a) {
        for (int i = 0; i < a.length; i++) {
            // X = -(1/λ) ln U
            double u = r.nextDouble();
            if (u <= 0.0)
                u = Double.MIN_VALUE;
            a[i].key = -Math.log(u) / LAMBDA;
        }
    }

    static double sortTimeMillis(Item[] a) {
        Comparator<Item> cmp = Comparator.comparingDouble(it -> it.key);
        long t0 = System.nanoTime();
        Arrays.sort(a, cmp);
        long t1 = System.nanoTime();
        return (t1 - t0) / 1_000_000.0;
    }

    static double mean(double[] x) {
        double s = 0;
        for (double v : x)
            s += v;
        return s / x.length;
    }

    static double variance(double[] x) {
        double m = mean(x), s2 = 0;
        for (double v : x) {
            double d = v - m;
            s2 += d * d;
        }
        return s2 / (x.length - 1);
    }

    // χ² на нормальність часу: рівні по ширині інтервали [min;max], E_i = n *
    // (F(R)-F(L)), df = m-1-2
    static void chi2Normal(double[] sample, String label) {
        int n = sample.length;
        double mu = mean(sample);
        double sd = Math.sqrt(variance(sample));
        if (sd <= 0) {
            System.out.printf("[%s] sd=0, χ² не визначено%n", label);
            return;
        }

        double min = sample[0], max = sample[0];
        for (int i = 1; i < n; i++) {
            if (sample[i] < min)
                min = sample[i];
            if (sample[i] > max)
                max = sample[i];
        }

        int m = Math.max(5, Math.min(10, n / 5)); // щоб E_i ≳ 5
        double width = (max - min) / m;
        int[] obs = new int[m];
        for (double x : sample) {
            int idx = (int) ((x - min) / width);
            if (idx < 0)
                idx = 0;
            if (idx >= m)
                idx = m - 1;
            obs[idx]++;
        }

        NormalDistribution N = new NormalDistribution(mu, sd);
        double chi2 = 0.0;
        System.out.println("\nІНТЕРВАЛИ ТА ЧАСОВІ ЧАСТОТИ (" + label + "):");
        for (int i = 0; i < m; i++) {
            double L = min + i * width;
            double R = (i == m - 1) ? max : L + width;
            double p = N.cumulativeProbability(R) - N.cumulativeProbability(L); // E_i = n * p
            double Ei = Math.max(1e-12, p * n);
            double d = obs[i] - Ei;
            chi2 += d * d / Ei;
            System.out.printf("[%.3f; %.3f): obs=%d, E=%.2f%n", L, R, obs[i], Ei);
        }
        int df = m - 1 - 2;
        System.out.printf("χ² = %.4f, df = %d%n", chi2, df);
    }

    static void runCase(String label, RunnableFiller filler) throws Exception {
        Random r = new Random(SEED);
        Item[] items = new Item[N];
        for (int i = 0; i < N; i++)
            items[i] = new Item();

        double[] times = new double[REPS];
        for (int t = 0; t < REPS; t++) {
            filler.fill(r, items);
            times[t] = sortTimeMillis(items);
        }

        double mu = mean(times);
        double var = variance(times);
        System.out.printf("%n=== %s: N=%d, REPS=%d, seed=%d ===%n", label, N, REPS, SEED);
        System.out.printf("Середній час (мс): %.3f%n", mu);
        System.out.printf("Дисперсія часу:    %.3f%n", var);

        double min = times[0], max = times[0];
        for (int i = 1; i < times.length; i++) {
            if (times[i] < min)
                min = times[i];
            if (times[i] > max)
                max = times[i];
        }
        String title = String.format("Sort time (ms) — %s, N=%d, REPS=%d, seed=%d", label, N, REPS, SEED);
        String out = String.format("sort_time_%s_hist_%dbins.png", label.replaceAll("\\W+", "_").toLowerCase(),
                HIST_BINS);
        HistogramImage.saveRangePng(times, HIST_BINS, min, max, title, out, 900, 550);
        System.out.println("PNG: " + out);

        chi2Normal(times, label);
    }

    @FunctionalInterface
    interface RunnableFiller {
        void fill(Random r, Item[] a);
    }

    public static void main(String[] args) throws Exception {
        runCase("Uniform U(0,1)", SortTimeStudy::fillUniform);
        runCase("Normal N(a=2,o=1.5)", SortTimeStudy::fillNormal);
        runCase("Exponential Exp(λ=1.0)", SortTimeStudy::fillExponential);
    }
}
