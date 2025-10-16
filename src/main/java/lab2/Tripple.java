package lab2;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

class Server {
    final String name;
    final double meanService;
    final int maxQueue;
    final int numChannels;
    final Deque<Double> q = new ArrayDeque<>();

    int busyCount = 0;
    double[] tNextDepartures;
    Random rand = new Random();

    List<Server> nextBlocks = new ArrayList<>();
    List<Double> nextProb = new ArrayList<>();

    double areaQ = 0.0;
    double areaBusy = 0.0;
    double sumWait = 0.0;
    int processed = 0;
    int rejected = 0;

    Server(String name, double meanService, int maxQueue, int numChannels) {
        this.name = name;
        this.meanService = meanService;
        this.maxQueue = maxQueue;
        this.numChannels = numChannels;
        this.tNextDepartures = new double[numChannels];
        Arrays.fill(tNextDepartures, Double.POSITIVE_INFINITY);
    }

    void addNext(Server target, double probability) {
        nextBlocks.add(target);
        nextProb.add(probability);
    }

    Server chooseNext() {
        if (nextBlocks.isEmpty())
            return null;
        double r = rand.nextDouble();
        double sum = 0;
        for (int i = 0; i < nextBlocks.size(); i++) {
            sum += nextProb.get(i);
            if (r <= sum)
                return nextBlocks.get(i);
        }
        return nextBlocks.get(nextBlocks.size() - 1);
    }

    double nextDepartureTime() {
        double tMin = Double.POSITIVE_INFINITY;
        for (double t : tNextDepartures)
            if (t < tMin)
                tMin = t;
        return tMin;
    }

    void accumulate(double dt) {
        areaQ += q.size() * dt;
        areaBusy += busyCount * dt;
    }

    void onArrival(double t) {
        if (busyCount < numChannels) {
            for (int i = 0; i < numChannels; i++) {
                if (tNextDepartures[i] == Double.POSITIVE_INFINITY) {
                    tNextDepartures[i] = t + FunRand.exp(meanService);
                    busyCount++;
                    break;
                }
            }
        } else {
            if (q.size() < maxQueue)
                q.addLast(t);
            else
                rejected++;
        }
    }

    boolean onDeparture(double t) {
        int idx = -1;
        for (int i = 0; i < numChannels; i++) {
            if (tNextDepartures[i] == t) {
                idx = i;
                break;
            }
        }
        if (idx == -1)
            return false;

        processed++;
        busyCount--;

        Server next = chooseNext();
        if (next != null) {
            System.out.printf("[%s] → [%s] у момент t=%.2f%n", name, next.name, t);
            next.onArrival(t);
            next.tryStart(t);
        } else {
            System.out.printf("[%s] → [DISPOSE] у момент t=%.2f%n", name, t);
        }

        if (!q.isEmpty()) {
            double arrival = q.removeFirst();
            sumWait += t - arrival;
            tNextDepartures[idx] = t + FunRand.exp(meanService);
            busyCount++;
        } else {
            tNextDepartures[idx] = Double.POSITIVE_INFINITY;
        }

        return true;
    }

    void tryStart(double t) {
        while (!q.isEmpty() && busyCount < numChannels) {
            double arrival = q.removeFirst();
            sumWait += t - arrival;
            for (int i = 0; i < numChannels; i++) {
                if (tNextDepartures[i] == Double.POSITIVE_INFINITY) {
                    tNextDepartures[i] = t + FunRand.exp(meanService);
                    busyCount++;
                    break;
                }
            }
        }
    }

    double utilization(double T) {
        return (T > 0) ? areaBusy / (T * numChannels) : 0.0;
    }

    double avgQ(double T) {
        return (T > 0) ? areaQ / T : 0.0;
    }

    double avgWait() {
        return (processed > 0) ? sumWait / processed : 0.0;
    }
}

class MultiRouteLine {
    final double meanInterarrival;
    final double timeLimit;
    final Server s1, s2, s3;

    double t = 0.0;
    double tNextArrival = 0.0;

    int created = 0;
    int disposed = 0;

    MultiRouteLine(double meanInterarrival,
            double meanService1, double meanService2, double meanService3,
            double timeLimit) {
        this.meanInterarrival = meanInterarrival;
        this.timeLimit = timeLimit;
        int BIG = 100_000;

        s1 = new Server("PROCESS 1", meanService1, BIG, 2);
        s2 = new Server("PROCESS 2", meanService2, BIG, 2);
        s3 = new Server("PROCESS 3", meanService3, BIG, 1);

        // --- маршрути ---
        // 80% у PROCESS 2, 20% одразу у PROCESS 3
        s1.addNext(s2, 0.8);
        s1.addNext(s3, 0.2);

        // 90% у PROCESS 3, 10% назад у PROCESS 1
        s2.addNext(s3, 0.9);
        s2.addNext(s1, 0.1);

        // 100% вихід із системи
        s3.addNext(null, 1.0);

        tNextArrival = FunRand.exp(meanInterarrival);
    }

    void simulate() {
        while (t < timeLimit) {
            double tNext = Math.min(tNextArrival,
                    Math.min(s1.nextDepartureTime(),
                            Math.min(s2.nextDepartureTime(), s3.nextDepartureTime())));

            if (tNext > timeLimit)
                break;

            double dt = tNext - t;
            s1.accumulate(dt);
            s2.accumulate(dt);
            s3.accumulate(dt);
            t = tNext;

            if (t == tNextArrival) {
                onArrival();
            } else if (t == s1.nextDepartureTime()) {
                s1.onDeparture(t);
            } else if (t == s2.nextDepartureTime()) {
                s2.onDeparture(t);
            } else if (t == s3.nextDepartureTime()) {
                s3.onDeparture(t);
                disposed++;
            }
        }
    }

    void onArrival() {
        created++;
        System.out.printf("[CREATE] → [PROCESS 1] у момент t=%.2f%n", t);
        s1.onArrival(t);
        s1.tryStart(t);
        tNextArrival = t + FunRand.exp(meanInterarrival);
    }

    double throughput() {
        return disposed / t;
    }
}

public class Tripple {
    public static void main(String[] args) {
        double meanInterarrival = 2.0;
        double meanService1 = 1.2;
        double meanService2 = 1.5;
        double meanService3 = 1.0;
        double timeLimit = 1000;

        MultiRouteLine model = new MultiRouteLine(
                meanInterarrival, meanService1, meanService2, meanService3, timeLimit);
        model.simulate();

        System.out.println("\n=== ПІДСУМКИ ===");
        System.out.printf("Створено заявок: %d%n", model.created);
        System.out.printf("Видалено (DISPOSE): %d%n", model.disposed);
        System.out.printf("Пропускна здатність: %.4f%n", model.throughput());
        System.out.printf("Завантаження P1: %.3f%n", model.s1.utilization(model.t));
        System.out.printf("Завантаження P2: %.3f%n", model.s2.utilization(model.t));
        System.out.printf("Завантаження P3: %.3f%n", model.s3.utilization(model.t));
    }
}
