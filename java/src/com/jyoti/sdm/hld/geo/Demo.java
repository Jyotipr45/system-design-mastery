package com.jyoti.sdm.hld.geo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Demo {
    record Place(String name, double lat, double lng) {}

    /* ------------------------------ Geohash ------------------------------ */
    static final String BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz";
    static String geohash(double lat, double lng, int precision) {
        double[] la = {-90, 90}, lo = {-180, 180};
        StringBuilder sb = new StringBuilder(); int bit = 0, ch = 0; boolean even = true;
        while (sb.length() < precision) {
            double[] r = even ? lo : la; double v = even ? lng : lat, mid = (r[0] + r[1]) / 2;
            if (v >= mid) { ch |= 1 << (4 - bit); r[0] = mid; } else r[1] = mid;   // interleave lng/lat bits
            even = !even;
            if (++bit == 5) { sb.append(BASE32.charAt(ch)); bit = 0; ch = 0; }
        }
        return sb.toString();
    }

    /* ------------------------------ Quadtree ------------------------------ */
    static class QuadTree {
        final double x0, y0, x1, y1; final int cap; final List<Place> pts = new ArrayList<>(); QuadTree[] kids;
        QuadTree(double x0, double y0, double x1, double y1, int cap) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.cap = cap; }
        boolean contains(Place p) { return p.lng() >= x0 && p.lng() < x1 && p.lat() >= y0 && p.lat() < y1; }
        void insert(Place p) {
            if (!contains(p)) return;
            if (kids == null && pts.size() < cap) { pts.add(p); return; }
            if (kids == null) split();
            for (QuadTree k : kids) k.insert(p);
        }
        private void split() {
            double mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
            kids = new QuadTree[]{new QuadTree(x0, y0, mx, my, cap), new QuadTree(mx, y0, x1, my, cap), new QuadTree(x0, my, mx, y1, cap), new QuadTree(mx, my, x1, y1, cap)};
            for (Place p : pts) for (QuadTree k : kids) k.insert(p);
            pts.clear();
        }
        void range(double qx0, double qy0, double qx1, double qy1, List<Place> out, int[] visited) {
            visited[0]++;
            if (qx1 < x0 || qx0 > x1 || qy1 < y0 || qy0 > y1) return;   // prune whole quadrants
            for (Place p : pts) if (p.lng() >= qx0 && p.lng() <= qx1 && p.lat() >= qy0 && p.lat() <= qy1) out.add(p);
            if (kids != null) for (QuadTree k : kids) k.range(qx0, qy0, qx1, qy1, out, visited);
        }
        int depth() { if (kids == null) return 1; int d = 0; for (QuadTree k : kids) d = Math.max(d, k.depth()); return d + 1; }
    }

    static double km(double la1, double lo1, double la2, double lo2) {   // haversine distance
        double dLa = Math.toRadians(la2 - la1), dLo = Math.toRadians(lo2 - lo1);
        double a = Math.sin(dLa / 2) * Math.sin(dLa / 2) + Math.cos(Math.toRadians(la1)) * Math.cos(Math.toRadians(la2)) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static void main(String[] args) {
        double meLat = 12.8452, meLng = 77.6602;      // Electronic City, Bengaluru
        System.out.println("geohash of Electronic City at precision 5/6/7: " + geohash(meLat, meLng, 5) + " / " + geohash(meLat, meLng, 6) + " / " + geohash(meLat, meLng, 7));
        System.out.println("nearby points share a prefix: " + geohash(12.8460, 77.6610, 6) + " vs " + geohash(meLat, meLng, 6));

        Random r = new Random(9);
        List<Place> drivers = new ArrayList<>();
        for (int i = 0; i < 200_000; i++) drivers.add(new Place("d" + i, 12.6 + r.nextDouble() * 0.7, 77.3 + r.nextDouble() * 0.7));

        Map<String, List<Place>> cells = new HashMap<>();
        for (Place p : drivers) cells.computeIfAbsent(geohash(p.lat(), p.lng(), 6), k -> new ArrayList<>()).add(p);
        List<Place> inCell = cells.getOrDefault(geohash(meLat, meLng, 6), List.of());
        System.out.println("geohash index: " + cells.size() + " cells; my cell has " + inCell.size() + " drivers (also check the 8 neighbours in real use)");

        QuadTree qt = new QuadTree(77.0, 12.0, 78.0, 13.5, 64);
        drivers.forEach(qt::insert);
        List<Place> found = new ArrayList<>(); int[] visited = {0};
        double d = 0.02;  // ~2 km box
        qt.range(meLng - d, meLat - d, meLng + d, meLat + d, found, visited);
        found.sort(Comparator.comparingDouble(p -> km(meLat, meLng, p.lat(), p.lng())));
        System.out.printf("quadtree depth %d: box query visited %d nodes (not 200,000 points), found %d drivers, nearest %.2f km away%n",
            qt.depth(), visited[0], found.size(), km(meLat, meLng, found.get(0).lat(), found.get(0).lng()));
    }
}
