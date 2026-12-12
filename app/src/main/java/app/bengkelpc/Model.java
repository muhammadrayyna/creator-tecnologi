package app.bengkelpc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Logika murni game (tanpa Android) supaya bisa diuji di JVM. */
public class Model {
    public static final int CASE = 0, MOBO = 1, CPU = 2, RAM = 3, GPU = 4, PSU = 5, SSD = 6, COOL = 7, NCAT = 8;
    public static final String[] CAT_NAME = {"Casing", "Motherboard", "CPU", "RAM", "GPU", "PSU", "SSD", "Cooler"};
    public static final int BASE_WATTS = 50;

    /**
     * Arti field per kategori:
     * CASE: val=0 hanya mATX, 1 muat ATX.
     * MOBO: sock=soket CPU, ram=jenis RAM, val=0 mATX / 1 ATX.
     * CPU: sock, score, watts.  RAM: ram=jenis, val=GB.
     * GPU: score, watts.  PSU: val=watt.  SSD: val=GB.
     */
    public static class Part {
        public int id, cat;
        public String name, sock = "", ram = "";
        public int val, score, watts, price;
        public int dur = 100;
        public int dust = 0;
        /** Kapasitas slot: CASE n1=bay drive, n2=slot GPU; MOBO n1=slot RAM, n2=port SATA, n3=slot GPU. */
        public int n1, n2, n3;

        Part(int cat, String name, String sock, String ram, int val, int score, int watts, int price) {
            this.cat = cat; this.name = name; this.sock = sock; this.ram = ram;
            this.val = val; this.score = score; this.watts = watts; this.price = price;
        }

        public Part copy() {
            Part p = new Part(cat, name, sock, ram, val, score, watts, price);
            p.id = id; p.dur = dur; p.dust = dust; p.n1 = n1; p.n2 = n2; p.n3 = n3;
            return p;
        }

        public String info() {
            switch (cat) {
                case CASE: return val == 1 ? "Muat ATX / mATX" : "Hanya mATX";
                case MOBO: return sock + " | " + ram + " | " + (val == 1 ? "ATX" : "mATX");
                case CPU: return sock + " | skor " + score + " | " + watts + "W";
                case RAM: return ram + " | " + val + " GB";
                case GPU: return "skor " + score + " | " + watts + "W";
                case PSU: return val + " W";
                case COOL: return "pendingin " + val;
                default: return val >= 1000 ? (val / 1000) + " TB" : val + " GB";
            }
        }
    }

    public static final List<Part> CATALOG = new ArrayList<Part>();

    private static void add(int cat, String n, String sock, String ram, int val, int score, int watts, int price) {
        Part p = new Part(cat, n, sock, ram, val, score, watts, price);
        p.id = CATALOG.size();
        CATALOG.add(p);
    }

    private static void caps(int id, int a, int b, int c) {
        Part p = CATALOG.get(id);
        p.n1 = a; p.n2 = b; p.n3 = c;
    }

    static {
        add(CASE, "Casing Mini", "", "", 0, 0, 0, 300);
        add(CASE, "Casing Tower", "", "", 1, 0, 0, 500);
        add(CASE, "Casing Tower RGB", "", "", 1, 0, 0, 900);

        add(MOBO, "Board A1 (mini)", "S1", "D3", 0, 0, 0, 400);
        add(MOBO, "Board A2 Pro", "S1", "D4", 1, 0, 0, 700);
        add(MOBO, "Board G1 Gaming", "S2", "D4", 1, 0, 0, 1200);

        caps(0, 2, 1, 0);
        caps(1, 4, 2, 0);
        caps(2, 6, 2, 0);
        caps(3, 2, 2, 1);
        caps(4, 4, 4, 1);
        caps(5, 4, 6, 2);

        add(CPU, "Chip Lite", "S1", "", 0, 20, 45, 350);
        add(CPU, "Chip Plus", "S1", "", 0, 40, 65, 650);
        add(CPU, "Chip Ace", "S2", "", 0, 70, 95, 1100);
        add(CPU, "Chip Max", "S2", "", 0, 100, 125, 1800);

        add(RAM, "RAM 4GB", "", "D3", 4, 0, 0, 120);
        add(RAM, "RAM 8GB", "", "D3", 8, 0, 0, 200);
        add(RAM, "RAM 8GB", "", "D4", 8, 0, 0, 260);
        add(RAM, "RAM 16GB", "", "D4", 16, 0, 0, 450);

        add(GPU, "Grafis Basic", "", "", 0, 25, 75, 600);
        add(GPU, "Grafis Mid", "", "", 0, 55, 150, 1200);
        add(GPU, "Grafis Ultra", "", "", 0, 90, 250, 2500);

        add(PSU, "PSU 300W", "", "", 300, 0, 0, 250);
        add(PSU, "PSU 450W", "", "", 450, 0, 0, 400);
        add(PSU, "PSU 650W", "", "", 650, 0, 0, 700);
        add(PSU, "PSU 850W", "", "", 850, 0, 0, 1100);

        add(SSD, "SSD 120GB", "", "", 120, 0, 0, 150);
        add(SSD, "SSD 256GB", "", "", 256, 0, 0, 250);
        add(SSD, "SSD 512GB", "", "", 512, 0, 0, 400);
        add(SSD, "SSD 1TB", "", "", 1000, 0, 0, 700);

        add(COOL, "Kipas Standar", "", "", 40, 0, 0, 120);
        add(COOL, "Kipas Tower", "", "", 70, 0, 0, 300);
        add(COOL, "Pendingin Cair", "", "", 100, 0, 0, 700);
    }

    public static List<Part> startingInventory() {
        List<Part> l = new ArrayList<Part>();
        int[] ids = {0, 3, 6, 10, 11, 17, 21, 25};
        for (int i : ids) l.add(CATALOG.get(i).copy());
        return l;
    }

    // ------------------------------------------------------------------ rakitan

    public static class Build {
        /** Komponen pertama tiap kategori. */
        public Part[] slot = new Part[NCAT];
        /** Komponen tambahan (RAM, SSD, GPU ke-2 dan seterusnya). */
        @SuppressWarnings("unchecked")
        public ArrayList<Part>[] more = new ArrayList[NCAT];

        public List<Part> list(int cat) {
            List<Part> r = new ArrayList<Part>();
            if (slot[cat] != null) r.add(slot[cat]);
            if (more[cat] != null) r.addAll(more[cat]);
            return r;
        }

        public List<Part> all() {
            List<Part> r = new ArrayList<Part>();
            for (int i = 0; i < NCAT; i++) r.addAll(list(i));
            return r;
        }

        public int count(int cat) { return list(cat).size(); }

        public boolean has(Part p) {
            for (Part q : list(p.cat)) if (q == p) return true;
            return false;
        }

        public int sum(int cat) {
            int s = 0;
            for (Part q : list(cat)) s += q.val;
            return s;
        }

        public void put(Part p) {
            if (slot[p.cat] == null) slot[p.cat] = p;
            else {
                if (more[p.cat] == null) more[p.cat] = new ArrayList<Part>();
                more[p.cat].add(p);
            }
        }

        public void remove(Part p) {
            int c = p.cat;
            if (slot[c] == p) {
                if (more[c] != null && !more[c].isEmpty()) slot[c] = more[c].remove(0);
                else slot[c] = null;
            } else if (more[c] != null) {
                more[c].remove(p);
            }
        }

        public void clearCat(int cat) {
            slot[cat] = null;
            more[cat] = null;
        }
    }

    /** Jumlah maksimal komponen pada kategori, sesuai casing dan motherboard. */
    public static int capacity(Build b, int cat) {
        Part cs = b.slot[CASE], mb = b.slot[MOBO];
        switch (cat) {
            case RAM: return mb == null ? 1 : mb.n1;
            case SSD: {
                int a = cs == null ? 1 : cs.n1, c = mb == null ? 1 : mb.n2;
                return Math.max(1, Math.min(a, c));
            }
            case GPU: {
                int a = cs == null ? 1 : cs.n2, c = mb == null ? 1 : mb.n3;
                return Math.max(1, Math.min(a, c));
            }
            default: return 1;
        }
    }

    /** Pasang komponen. Mengembalikan pesan galat, atau null bila berhasil. */
    public static String install(Build b, Part p) {
        if (b.has(p)) return null;
        int cat = p.cat;
        if (cat == RAM || cat == SSD || cat == GPU) {
            if (b.count(cat) >= capacity(b, cat)) return "Slot " + CAT_NAME[cat] + " penuh (maks " + capacity(b, cat) + ")";
            b.put(p);
        } else {
            b.clearCat(cat);
            b.put(p);
        }
        return null;
    }

    public static int totalWatts(Build b) {
        int w = BASE_WATTS;
        if (b.slot[CPU] != null) w += b.slot[CPU].watts;
        for (Part g : b.list(GPU)) w += g.watts;
        return w;
    }

    public static int perfScore(Build b) {
        int s = 0;
        if (b.slot[CPU] != null) s += b.slot[CPU].score;
        List<Part> gl = b.list(GPU);
        for (int i = 0; i < gl.size(); i++) s += i == 0 ? gl.get(i).score : gl.get(i).score / 2;
        return s;
    }

    /** Daftar masalah yang membuat PC tidak bisa menyala. Kosong = aman. */
    public static List<String> issues(Build b) {
        List<String> r = new ArrayList<String>();
        int[] need = {CASE, MOBO, CPU, RAM, PSU, SSD, COOL};
        for (int c : need) {
            if (b.slot[c] == null) r.add("Belum ada " + CAT_NAME[c]);
        }
        Part mb = b.slot[MOBO];
        if (mb != null && b.slot[CPU] != null && !mb.sock.equals(b.slot[CPU].sock)) {
            r.add("Soket CPU tidak cocok dengan motherboard");
        }
        if (mb != null) {
            for (Part rm : b.list(RAM)) {
                if (!mb.ram.equals(rm.ram)) { r.add("Jenis RAM tidak cocok dengan motherboard"); break; }
            }
        }
        for (int cat : new int[]{RAM, SSD, GPU}) {
            if (b.count(cat) > capacity(b, cat)) r.add("Terlalu banyak " + CAT_NAME[cat] + " (maks " + capacity(b, cat) + ")");
        }
        if (mb != null && b.slot[CASE] != null && mb.val > b.slot[CASE].val) {
            r.add("Motherboard terlalu besar untuk casing");
        }
        if (b.slot[PSU] != null) {
            int w = totalWatts(b);
            if (w > b.slot[PSU].val) r.add("Daya kurang: butuh " + w + "W, PSU " + b.slot[PSU].val + "W");
        }
        return r;
    }

    /** Cek singkat apakah komponen p cocok dengan rakitan saat ini (untuk petunjuk warna). */
    public static boolean fits(Build b, Part p) {
        Part mb = b.slot[MOBO];
        switch (p.cat) {
            case CPU: return mb == null || mb.sock.equals(p.sock);
            case RAM: return mb == null || mb.ram.equals(p.ram);
            case MOBO:
                if (b.slot[CPU] != null && !b.slot[CPU].sock.equals(p.sock)) return false;
                for (Part rm : b.list(RAM)) if (!rm.ram.equals(p.ram)) return false;
                if (b.slot[CASE] != null && p.val > b.slot[CASE].val) return false;
                return true;
            case CASE: return mb == null || mb.val <= p.val;
            default: return true;
        }
    }

    // -------------------------------------------------------------------- order

    public static class Order {
        public String client, title, text;
        public int minScore, minRam, minSsd, reward, os;
        public boolean needGpu;
    }

    static final String[] CLIENTS = {"Emmanuel", "Emily", "Travis", "Jason", "Daniel", "Matthew", "Sari", "Budi", "Rina", "Dewi"};
    // judul, skor, ram, ssd, gpu, hadiah
    static final Object[][] TEMPLATES = {
        {"PC kantor ringan", 20, 4, 120, false, 600},
        {"PC kuliah", 40, 8, 256, false, 1100},
        {"PC gamer pemula", 70, 8, 256, true, 1900},
        {"PC desain grafis", 90, 16, 512, true, 2600},
        {"PC edit video", 120, 16, 512, true, 3400},
        {"PC streamer", 160, 16, 1000, true, 4600},
    };

    public static Order makeOrder(Random rnd, int level) {
        int max = Math.min(TEMPLATES.length - 1, level + 1);
        Object[] t = TEMPLATES[rnd.nextInt(max + 1)];
        Order o = new Order();
        o.client = CLIENTS[rnd.nextInt(CLIENTS.length)];
        o.title = (String) t[0];
        o.minScore = (Integer) t[1];
        o.minRam = (Integer) t[2];
        o.minSsd = (Integer) t[3];
        o.needGpu = (Boolean) t[4];
        o.reward = (Integer) t[5];
        o.text = "Halo, aku butuh " + o.title.toLowerCase() + ". Tolong rakitkan yang sesuai ya.";
        return o;
    }

    /** Suhu puncak saat beban penuh. Debu pada cooler dan CPU mengurangi pendinginan. */
    public static float temp(Build b) {
        Part c = b.slot[COOL];
        if (c == null) return 999f;
        float d = c.dust;
        if (b.slot[CPU] != null) d = (d + b.slot[CPU].dust) / 2f;
        float eff = c.val * (1f - d / 200f);
        return 30f + totalWatts(b) * 15f / eff;
    }

    public static boolean throttled(Build b) { return temp(b) >= 85f; }

    public static int effScore(Build b) {
        return throttled(b) ? Math.round(perfScore(b) * 0.8f) : perfScore(b);
    }

    public static boolean metScore(Build b, Order o) { return effScore(b) >= o.minScore; }
    public static boolean metRam(Build b, Order o) { return b.count(RAM) > 0 && b.sum(RAM) >= o.minRam; }
    public static boolean metSsd(Build b, Order o) { return b.count(SSD) > 0 && b.sum(SSD) >= o.minSsd; }
    public static boolean metGpu(Build b, Order o) { return !o.needGpu || b.slot[GPU] != null; }

    public static class Result {
        public boolean ok;
        public int met, total, stars, payout, xp;
        public float temp;
        public boolean crash, throttle;
        public String msg;
    }

    public static Result evaluate(Build b, Order o) {
        Result r = new Result();
        if (!issues(b).isEmpty()) {
            r.ok = false;
            r.msg = "PC tidak bisa menyala.";
            return r;
        }
        r.ok = true;
        r.temp = temp(b);
        r.throttle = r.temp >= 85f;
        if (r.temp >= 100f) {
            r.crash = true;
            r.total = 4;
            r.stars = 0;
            r.payout = 0;
            r.xp = 5;
            r.msg = "Error kritis! PC terlalu panas.";
            return r;
        }
        r.total = 4;
        if (metScore(b, o)) r.met++;
        if (metRam(b, o)) r.met++;
        if (metSsd(b, o)) r.met++;
        if (metGpu(b, o)) r.met++;
        if (r.met == r.total) {
            r.stars = 3;
            int sum = 0, n = 0;
            for (Part p : b.all()) { sum += p.dur; n++; }
            if (n > 0 && sum / n >= 70) r.stars++;
            int psu = b.slot[PSU].val;
            if (psu >= totalWatts(b) * 1.25f) r.stars++;
            r.msg = r.stars >= 5 ? "Sempurna! Terima kasih banyak." : "Sesuai pesananku, mantap.";
        } else {
            r.stars = Math.max(1, (3 * r.met) / r.total);
            r.msg = r.throttle ? "PC-nya panas dan jadi lambat..." : "Spesifikasinya kurang dari yang kuminta...";
        }
        r.payout = o.reward * (5 + r.stars) / 10;
        r.xp = 20 + 10 * r.stars;
        return r;
    }

    // ---- reputasi dan komplain ----
    public static int repDelta(int stars) {
        switch (stars) {
            case 5: return 6;
            case 4: return 3;
            case 3: return 1;
            case 2: return -4;
            case 1: return -8;
            default: return -12;
        }
    }

    /** Pengali bayaran dari reputasi 0..100 (50 = normal). */
    public static float repMult(int rep) { return 0.9f + rep / 500f; }

    /** Denda bila klien komplain (bintang 2 ke bawah). */
    public static int fine(Order o, Result r) { return r.stars <= 2 ? o.reward / 5 : 0; }

    static final String[] COMPLAINTS = {
        "Aku kecewa, PC-nya tidak seperti yang dijanjikan.",
        "Ini lambat sekali. Aku minta ganti rugi.",
        "Kualitas begini? Aku akan beri ulasan jelek.",
        "PC-nya bermasalah terus. Tolong lebih teliti lain kali."
    };

    public static String complaint(Random rnd) { return COMPLAINTS[rnd.nextInt(COMPLAINTS.length)]; }

    /** Keausan setelah pekerjaan; mengembalikan komponen yang rusak (durabilitas habis). */
    public static List<Part> applyWear(Build b, Random rnd) {
        List<Part> broken = new ArrayList<Part>();
        for (Part p : b.all()) {
            p.dur -= 6 + rnd.nextInt(9);
            p.dust = Math.min(100, p.dust + 8 + rnd.nextInt(11));
            if (p.dur <= 0) { p.dur = 0; broken.add(p); }
        }
        return broken;
    }
}
