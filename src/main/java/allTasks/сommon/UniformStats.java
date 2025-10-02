package allTasks.common;

public class UniformStats {

    public static double mean(double[] data) {
        double s = 0.0;
        for (int i = 0; i < data.length; i++)
            s += data[i];
        return s / data.length;
    }


    public static double variance(double[] data) {
        double mu = mean(data);
        double s2 = 0.0;
        for (int i = 0; i < data.length; i++) {
            double d = data[i] - mu;
            s2 += d * d;
        }
        return s2 / (data.length - 1);
    }

    public static int[] histogram(double[] data, int m) {
        int[] bins = new int[m];
        for (double x : data) {
            int idx = (int) (x * m);
            if (idx == m)
                idx = m - 1;
            bins[idx]++;
        }
        return bins;
    }

    public static void main(String[] args) throws Exception {
        int n = 1000;
        int m = 20;
        long seed = 123L;

        UniformBase gen = new UniformBase(seed);

        double[] arr = new double[n];
        for (int i = 0; i < n; i++)
            arr[i] = gen.uniform01();

        double mu = mean(arr);
        double var = variance(arr);
        System.out.printf("Середнє (\\hat{μ}): %.6f   [теорія 0.5]%n", mu);
        System.out.printf("Дисперсія (\\hat{σ}^2): %.6f   [теорія 1/12 ≈ 0.083333]%n", var);

        int[] hist = histogram(arr, m);
        // for (int i = 0; i < hist.length; i++) {
        //     System.out.printf("[%1.2f; %1.2f): %d%n",
        //             i / (double) m, (i + 1) / (double) m, hist[i]);
        // }

        String out = String.format("uniform_hist_%dbins_seed%s.png", m, seed);
        String title = String.format("Histogram U(0,1), n=%d, m=%d, seed=%s", n, m, seed);
        HistogramImage.saveUniform01Png(arr, m, title, out, 900, 550);
    }
}
