package lab3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class Main3 {

    static class Rand {
        static double exp(double m) {
            return -m * Math.log(1 - ThreadLocalRandom.current().nextDouble());
        }

        static double unif(double a, double b) {
            return a + (b - a) * ThreadLocalRandom.current().nextDouble();
        }

        static double erlang(int k, double mean) {
            double lambda = k / mean, p = 1;
            for (int i = 0; i < k; i++)
                p *= ThreadLocalRandom.current().nextDouble();
            return -Math.log(p) / lambda;
        }

        static int choice(double... p) {
            double x = ThreadLocalRandom.current().nextDouble(), s = 0;
            for (int i = 0; i < p.length; i++) {
                s += p[i];
                if (x <= s)
                    return i;
            }
            return p.length - 1;
        }
    }

    static class Server {
        boolean busy;
        double finish = Double.POSITIVE_INFINITY;
        Deque<Patient> q = new ArrayDeque<>();
        double areaQ = 0, areaBusy = 0;

        void accum(double dt) {
            areaQ += q.size() * dt;
            if (busy)
                areaBusy += dt;
        }
    }

    static class MultiServer {
        int n;
        boolean[] busy;
        double[] finish;
        Deque<Patient> q = new ArrayDeque<>();
        double areaQ = 0, areaBusy = 0;

        MultiServer(int n) {
            this.n = n;
            busy = new boolean[n];
            finish = new double[n];
            Arrays.fill(finish, Double.POSITIVE_INFINITY);
        }

        int free() {
            for (int i = 0; i < n; i++)
                if (!busy[i])
                    return i;
            return -1;
        }

        int imin() {
            double m = Double.POSITIVE_INFINITY;
            int id = -1;
            for (int i = 0; i < n; i++)
                if (finish[i] < m) {
                    m = finish[i];
                    id = i;
                }
            return id;
        }

        void accum(double dt) {
            areaQ += q.size() * dt;
            for (int i = 0; i < n; i++)
                if (busy[i])
                    areaBusy += dt;
        }
    }

    static class Patient {
        static long gid = 0;
        long id = ++gid;
        int type;
        double t0;

        Patient(int t, double tt) {
            type = t;
            t0 = tt;
        }
    }

    static class Ev implements Comparable<Ev> {
        double t;
        String tp;

        Ev(double t, String tp) {
            this.t = t;
            this.tp = tp;
        }

        public int compareTo(Ev o) {
            return Double.compare(t, o.t);
        }
    }

    public static void main(String[] a) {
        double T = 100000, t = 0;
        MultiServer doc = new MultiServer(2);
        MultiServer lab = new MultiServer(2);
        MultiServer esc = new MultiServer(3);
        Server reg = new Server();
        PriorityQueue<Ev> ev = new PriorityQueue<>();
        ev.add(new Ev(Rand.exp(15), "arr"));
        Map<Integer, Patient> docMap = new HashMap<>(), labMap = new HashMap<>(), escMap = new HashMap<>();
        Patient regP = null;
        double sum1 = 0, sum2 = 0, sum3 = 0, n1 = 0, n2 = 0, n3 = 0;
        List<Double> labArr = new ArrayList<>();

        while (!ev.isEmpty() && t < T) {
            Ev e = ev.poll();
            double dt = e.t - t;
            doc.accum(dt);
            lab.accum(dt);
            esc.accum(dt);
            reg.accum(dt);
            t = e.t;
            switch (e.tp) {
                case "arr": {
                    int type = 1 + Rand.choice(0.5, 0.1, 0.4);
                    Patient p = new Patient(type, t);
                    int k = doc.free();
                    if (k >= 0) {
                        doc.busy[k] = true;
                        doc.finish[k] = t + (type == 1 ? 15 : type == 2 ? 40 : 30);
                        docMap.put(k, p);
                        ev.add(new Ev(doc.finish[k], "doc" + k));
                    } else {
                        if (type == 1) {
                            List<Patient> tmp = new ArrayList<>(doc.q);
                            int pos = 0;
                            while (pos < tmp.size() && tmp.get(pos).type == 1)
                                pos++;
                            tmp.add(pos, p);
                            doc.q.clear();
                            doc.q.addAll(tmp);
                        } else
                            doc.q.addLast(p);
                    }
                    ev.add(new Ev(t + Rand.exp(15), "arr"));
                }
                    break;

                case "doc0":
                case "doc1": {
                    int id = e.tp.equals("doc0") ? 0 : 1;
                    Patient p = docMap.remove(id);
                    doc.busy[id] = false;
                    doc.finish[id] = Double.POSITIVE_INFINITY;
                    if (p.type == 1) {
                        int k = esc.free();
                        if (k >= 0) {
                            esc.busy[k] = true;
                            esc.finish[k] = t + Rand.unif(3, 8);
                            escMap.put(k, p);
                            ev.add(new Ev(esc.finish[k], "esc" + k));
                        } else
                            esc.q.addLast(p);
                    } else
                        ev.add(new Ev(t + Rand.unif(2, 5), "toLab"));

                    if (!doc.q.isEmpty()) {
                        Patient nx;
                        Iterator<Patient> it = doc.q.iterator();
                        int pos = -1, i = 0;
                        while (it.hasNext()) {
                            if (it.next().type == 1) {
                                pos = i;
                                break;
                            }
                            i++;
                        }
                        if (pos != -1) {
                            List<Patient> tmp = new ArrayList<>(doc.q);
                            nx = tmp.remove(pos);
                            doc.q.clear();
                            doc.q.addAll(tmp);
                        } else
                            nx = doc.q.pollFirst();
                        doc.busy[id] = true;
                        doc.finish[id] = t + (nx.type == 1 ? 15 : nx.type == 2 ? 40 : 30);
                        docMap.put(id, nx);
                        ev.add(new Ev(doc.finish[id], "doc" + id));
                    }
                }
                    break;

                case "toLab": {
                    labArr.add(t);
                    if (!reg.busy) {
                        reg.busy = true;
                        reg.finish = t + Rand.erlang(3, 4.5);
                        regP = new Patient(Rand.choice(0.0, 0.2, 0.8) + 2, t);
                        ev.add(new Ev(reg.finish, "reg"));
                    } else
                        reg.q.addLast(new Patient(Rand.choice(0.0, 0.2, 0.8) + 2, t));
                }
                    break;

                case "reg": {
                    reg.busy = false;
                    reg.finish = Double.POSITIVE_INFINITY;
                    int k = lab.free();
                    Patient p = !reg.q.isEmpty() ? reg.q.pollFirst() : regP;
                    if (k >= 0) {
                        lab.busy[k] = true;
                        lab.finish[k] = t + Rand.erlang(2, 4);
                        labMap.put(k, p);
                        ev.add(new Ev(lab.finish[k], "lab" + k));
                    } else
                        lab.q.addLast(p);
                    if (!reg.q.isEmpty()) {
                        reg.busy = true;
                        reg.finish = t + Rand.erlang(3, 4.5);
                        regP = reg.q.peekFirst();
                        ev.add(new Ev(reg.finish, "reg"));
                    }
                }
                    break;

                case "lab0":
                case "lab1": {
                    int id = e.tp.equals("lab0") ? 0 : 1;
                    Patient p = labMap.remove(id);
                    lab.busy[id] = false;
                    lab.finish[id] = Double.POSITIVE_INFINITY;
                    if (p.type == 2)
                        ev.add(new Ev(t + Rand.unif(2, 5), "ret"));
                    else {
                        sum3 += t - p.t0;
                        n3++;
                    }
                    if (!lab.q.isEmpty()) {
                        Patient nx = lab.q.pollFirst();
                        lab.busy[id] = true;
                        lab.finish[id] = t + Rand.erlang(2, 4);
                        labMap.put(id, nx);
                        ev.add(new Ev(lab.finish[id], "lab" + id));
                    }
                }
                    break;

                case "ret": {
                    Patient p = new Patient(1, t);
                    int k = doc.free();
                    if (k >= 0) {
                        doc.busy[k] = true;
                        doc.finish[k] = t + 15;
                        docMap.put(k, p);
                        ev.add(new Ev(doc.finish[k], "doc" + k));
                    } else {
                        List<Patient> tmp = new ArrayList<>(doc.q);
                        int pos = 0;
                        while (pos < tmp.size() && tmp.get(pos).type == 1)
                            pos++;
                        tmp.add(pos, p);
                        doc.q.clear();
                        doc.q.addAll(tmp);
                    }
                }
                    break;

                case "esc0":
                case "esc1":
                case "esc2": {
                    int id = e.tp.equals("esc0") ? 0 : e.tp.equals("esc1") ? 1 : 2;
                    Patient p = escMap.remove(id);
                    esc.busy[id] = false;
                    esc.finish[id] = Double.POSITIVE_INFINITY;
                    sum1 += t - p.t0;
                    n1++;
                    if (!esc.q.isEmpty()) {
                        Patient nx = esc.q.pollFirst();
                        esc.busy[id] = true;
                        esc.finish[id] = t + Rand.unif(3, 8);
                        escMap.put(id, nx);
                        ev.add(new Ev(esc.finish[id], "esc" + id));
                    }
                }
                    break;
            }
        }

        double TT = t;
        System.out.println("РЕЗУЛЬТАТИ:");
        System.out.printf("Лікарі завантаження %.3f черга %.3f%n", doc.areaBusy / (TT * 2), doc.areaQ / TT);
        System.out.printf("Реєстратура завантаження %.3f черга %.3f%n", reg.areaBusy / TT, reg.areaQ / TT);
        System.out.printf("Лаборанти завантаження %.3f черга %.3f%n", lab.areaBusy / (TT * 2), lab.areaQ / TT);
        System.out.printf("Супровідні завантаження %.3f черга %.3f%n", esc.areaBusy / (TT * 3), esc.areaQ / TT);
        System.out.printf("Середній інтервал прибуттів у лаб. %.3f%n",
                (labArr.size() > 1) ? (labArr.get(labArr.size() - 1) - labArr.get(0)) / (labArr.size() - 1) : 0);
        System.out.printf("Середній час у системі тип1+2 %.3f%n", n1 > 0 ? sum1 / n1 : 0);
        System.out.printf("Середній час у системі тип3 %.3f%n", n3 > 0 ? sum3 / n3 : 0);
    }
}