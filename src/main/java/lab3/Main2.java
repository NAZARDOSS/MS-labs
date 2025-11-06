package lab3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class Main2 {

    static class Rand {
        static double exp(double mean) {
            return -mean * Math.log(1 - ThreadLocalRandom.current().nextDouble());
        }

        static double norm(double m, double s) {
            double u1 = ThreadLocalRandom.current().nextDouble();
            double u2 = ThreadLocalRandom.current().nextDouble();
            double z = Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
            double v = m + s * z;
            return v < 0 ? 0 : v;
        }
    }

    static class Server {
        final String name;
        boolean busy;
        double finish;
        final int qmax;
        final Deque<Double> queue = new ArrayDeque<>();
        double areaQ = 0, areaBusy = 0;
        long done = 0;
        double curEnter = 0;

        Server(String n, int q) {
            name = n;
            qmax = q;
            finish = Double.POSITIVE_INFINITY;
        }

        int qlen() {
            return queue.size();
        }

        void accum(double dt) {
            areaQ += qlen() * dt;
            if (busy)
                areaBusy += dt;
        }

        void start(double now, double serv, double enter) {
            busy = true;
            finish = now + serv;
            curEnter = enter;
        }

        double end(double now) {
            busy = false;
            double soj = now - curEnter;
            finish = Double.POSITIVE_INFINITY;
            done++;
            return soj;
        }
    }

    static class Model {
        double t = 0, nextArr;
        final Server s1, s2;
        final double meanArr = 0.5, meanServ = 0.3;
        int totalIn = 0, lost = 0, switches = 0;
        double areaN = 0, sumSojourn = 0;
        final List<Double> depTimes = new ArrayList<>();

        Model() {
            s1 = new Server("S1", 3);
            s2 = new Server("S2", 3);
            s1.busy = true;
            s2.busy = true;
            s1.finish = Rand.norm(1.0, 0.3);
            s2.finish = Rand.norm(1.0, 0.3);
            s1.queue.addLast(0.0);
            s1.queue.addLast(0.0);
            s2.queue.addLast(0.0);
            s2.queue.addLast(0.0);
            nextArr = 0.1;
        }

        int totalInSys() {
            int n = (s1.busy ? 1 : 0) + (s2.busy ? 1 : 0);
            return n + s1.qlen() + s2.qlen();
        }

        void arrive() {
            totalIn++;
            if (totalInSys() >= 8) {
                lost++;
                nextArr = t + Rand.exp(meanArr);
                return;
            }

            Server dest = (s1.qlen() == s2.qlen()) ? s1 : (s1.qlen() < s2.qlen() ? s1 : s2);
            Server other = (dest == s1) ? s2 : s1;

            if (!dest.busy)
                dest.start(t, Rand.exp(meanServ), t);
            else {
                if (dest.qlen() < dest.qmax)
                    dest.queue.addLast(t);
                else if (!other.busy)
                    other.start(t, Rand.exp(meanServ), t);
                else if (other.qlen() < other.qmax)
                    other.queue.addLast(t);
                else
                    lost++;
            }

            checkSwitch();
            nextArr = t + Rand.exp(meanArr);
        }

        void checkSwitch() {
            int d = Math.abs(s1.qlen() - s2.qlen());
            if (d >= 2) {
                Server longer = (s1.qlen() > s2.qlen()) ? s1 : s2;
                Server shorter = (longer == s1) ? s2 : s1;
                if (!longer.queue.isEmpty() && shorter.qlen() < shorter.qmax) {
                    Double moved = longer.queue.pollLast();
                    shorter.queue.addLast(moved);
                    switches++;
                }
            }
        }

        void endServ(Server s) {
            double soj = s.end(t);
            sumSojourn += soj;
            depTimes.add(t);
            if (!s.queue.isEmpty()) {
                double a = s.queue.pollFirst();
                s.start(t, Rand.exp(meanServ), a);
            }
            checkSwitch();
        }

        void run(double T) {
            while (t < T) {
                double next = nextArr;
                Server se = null;
                if (s1.finish < next) {
                    next = s1.finish;
                    se = s1;
                }
                if (s2.finish < next) {
                    next = s2.finish;
                    se = s2;
                }

                double dt = next - t;
                s1.accum(dt);
                s2.accum(dt);
                areaN += totalInSys() * dt;
                t = next;

                if (se != null)
                    endServ(se);
                else
                    arrive();
            }
            print();
        }

        void print() {
            double T = t;
            System.out.println("РЕЗУЛЬТАТИ:");
            for (Server s : new Server[] { s1, s2 }) {
                System.out.println(s.name);
                System.out.printf(" завантаження %.3f%n", s.areaBusy / T);
                System.out.printf(" сер. довж. черги %.3f%n", s.areaQ / T);
                System.out.printf(" обслуговано %d%n", s.done);
            }
            double avgN = areaN / T;
            double avgDep = (depTimes.size() > 1)
                    ? (depTimes.get(depTimes.size() - 1) - depTimes.get(0)) / (depTimes.size() - 1)
                    : 0;
            double avgW = depTimes.isEmpty() ? 0 : sumSojourn / depTimes.size();
            System.out.printf("Середнє число у банку %.3f%n", avgN);
            System.out.printf("Середній інтервал між від'їздами %.3f%n", avgDep);
            System.out.printf("Середній час перебування %.3f%n", avgW);
            System.out.printf("Відмов %.2f%%%n", lost * 100.0 / totalIn);
            System.out.printf("Змін смуг %d%n", switches);
        }
    }

    public static void main(String[] args) {
        Model m = new Model();
        m.run(10000);
    }
}
