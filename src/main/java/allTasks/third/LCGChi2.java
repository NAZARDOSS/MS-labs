package allTasks.third;

public final class LCGChi2 {

    private LCGChi2() {}

        public static double runAndPrint(double[] sample, int m) {
        int n = sample.length;
        int[] bins = new int[m];

        
        for (double x : sample) {
            int idx = (int) (x * m);
            if (idx < 0) idx = 0;
            if (idx >= m) idx = m - 1; // захист на випадок x==1.0
            bins[idx]++;
        }

     
        System.out.println("\nІНТЕРВАЛИ ТА ЧАСТОТИ (U(0,1), рівні по ширині):");
        for (int i = 0; i < m; i++) {
            double L = i / (double) m;
            double R = (i + 1) / (double) m;
            System.out.printf("[%.2f; %.2f): %d%n", L, R, bins[i]);
        }

        // χ²: очікуване E = n/m; df = m - 1
        double expected = n / (double) m;
        double chi2 = 0.0;
        for (int c : bins) {
            double d = c - expected;
            chi2 += d * d / expected;
        }

        int df = m - 1;
        System.out.printf("%nχ² = %.4f, df = %d, E = n/m = %.2f%n",
                chi2, df, expected);
        return chi2;
    }
}
