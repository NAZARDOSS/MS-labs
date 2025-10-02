package allTasks.third;

import allTasks.common.HistogramImage;

public class ThirdGenerator {

    // ---- параметри LCG ----
    private final long a;
    private final long c;
    private long z; // поточний стан (seed)

    // значення з умови
    public static final long A_DEFAULT = powLong(5L, 13); // 5^13 = 1_220_703_125
    public static final long C_DEFAULT = 1L << 31; // 2^31 = 2_147_483_648

    public ThirdGenerator(long seed) {
        this(seed, A_DEFAULT, C_DEFAULT);
    }

    public ThirdGenerator(long seed, long a, long c) {
        if (c <= 0)
            throw new IllegalArgumentException("c must be > 0");
        this.a = a;
        this.c = c;
        this.z = Math.floorMod(seed, c);
        if (this.z == 0)
            this.z = 1;
    }

    public double uniform01() {
        z = (a * z) % c;
        return (double) z / c; // x ∈ [0,1)
    }

    public double[] sample(int n) {
        double[] x = new double[n];
        for (int i = 0; i < n; i++)
            x[i] = uniform01();
        return x;
    }

    public static double mean(double[] data) {
        double s = 0.0;
        for (double v : data)
            s += v;
        return s / data.length;
    }

    public static double variance(double[] data) {
        double mu = mean(data);
        double s2 = 0.0;
        for (double v : data) {
            double d = v - mu;
            s2 += d * d;
        }
        return s2 / (data.length - 1);
    }

    private static long powLong(long base, int exp) {
        long r = 1;
        for (int i = 0; i < exp; i++)
            r *= base;
        return r;
    }

    public static void main(String[] args) throws Exception {
        int n = 1000;
        int m = 20;
        long seed = 123L;
        long a = A_DEFAULT; // 5^13 (як у практикумі)
        long c = C_DEFAULT; // 2^31 (як у практикумі)

        System.out.printf("%n=== LCG: a=%d, c=%d, n=%d, m=%d, seed=%d ===%n",
                a, c, n, m, seed);

        ThirdGenerator g = new ThirdGenerator(seed, a, c);
        double[] arr = g.sample(n);

        // for (int i = 0; i < 5; i++) {
        // System.out.printf("x[%d]=%.6f%n", i, arr[i]);
        // }

        double mu = mean(arr);
        double var = variance(arr);
        System.out.printf("Середнє:   %.6f  (теорія 0.5)%n", mu);
        System.out.printf("Дисперсія: %.6f  (теорія: 1/12 ≈ 0.083333)%n", var);

        LCGChi2.runAndPrint(arr, m);

        String title = String.format("LCG U(0,1): a=%d, c=%d, n=%d, m=%d, seed=%d", a, c, n, m, seed);
        String out = String.format("lcg_hist_%dbins_a%d_c%d_seed%d.png", m, a, c, seed);
        HistogramImage.saveUniform01Png(arr, m, title, out, 900, 550);
        System.out.println("OK: збережено файл " + out);
    }
}