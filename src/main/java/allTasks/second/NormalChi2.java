package allTasks.second;

import org.apache.commons.math3.distribution.NormalDistribution;

public final class NormalChi2 {
    private NormalChi2() {
    }

    public static double runAndPrint(double[] sample, double a, double sigma, int m) {
        int n = sample.length;
        // 1) Межі рівних по ширині інтервалів на [min; max] (як у практикумі)
        double min = sample[0], max = sample[0];
        for (int i = 1; i < n; i++) {
            if (sample[i] < min)
                min = sample[i];
            if (sample[i] > max)
                max = sample[i];
        }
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

        // 2) Очікувані через CDF нормального розподілу
        NormalDistribution N = new NormalDistribution(a, sigma);
        double chi2 = 0.0;
        System.out.println("\nІНТЕРВАЛИ, очікувані й спостережені частоти:");
        for (int i = 0; i < m; i++) {
            double L = min + i * width;
            double R = (i == m - 1) ? max : L + width;
            double p = N.cumulativeProbability(R) - N.cumulativeProbability(L); // F(R)-F(L)
            double Ei = Math.max(1e-12, p * n); // захист від нуля; правило χ²: бажано Ei ≥ 5
            double diff = obs[i] - Ei;
            chi2 += diff * diff / Ei;

            System.out.printf("[%7.4f; %7.4f): obs=%4d, E=%.2f%n", L, R, obs[i], Ei);
        }

        int df = m - 1; // параметри не оцінювались у цій перевірці
        System.out.printf("%nχ² = %.4f, df = %d%n", chi2, df);
        System.out.println("Нотатка: якщо деякі E_i < 5 — об’єднай сусідні інтервали (класичне правило χ²).");
        return chi2;
    }
}
