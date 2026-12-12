package app.bengkelpc;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

import app.bengkelpc.Model.Build;
import app.bengkelpc.Model.Order;
import app.bengkelpc.Model.Part;
import app.bengkelpc.Model.Result;

/** Seluruh tampilan game (gambar sementara dari bentuk dasar; aset asli menyusul). */
public class GameView extends View {
    static final int W = 1280, H = 720;
    static final int S_HUB = 0, S_ORDERS = 1, S_BUILD = 2, S_SHOP = 3, S_RESULT = 4, S_CLEAN = 5, S_TEST = 6, S_APPS = 7, S_DESK = 8;

    static final int B_ORDERS = 1, B_SHOP = 2, B_BUILD = 3, B_CLEAN = 4, B_MYPC = 5, B_APPS = 6, B_BACK2 = 7, B_MON = 8, B_BACK3 = 9, B_PWR = 200, B_MPWR = 201, B_OS = 110, B_ICON = 120, B_APPBUY = 90, B_APPA = 100, B_CPART = 70, B_DONE = 85, B_TAB = 10, B_ACT = 20, B_SEND = 21, B_BACK = 22,
            B_BACK4 = 23, B_OSEL = 150, B_REJECT = 160, B_ROW = 30, B_ACCEPT = 40, B_BUY = 50, B_OK = 60;

    private static class Btn {
        RectF r;
        int id;
        boolean on;
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private final ArrayList<Btn> btns = new ArrayList<Btn>();
    private boolean buildPick = false;
    private int ordSel = 0;
    private float sc = 1f, ox = 0f, oy = 0f, ex = 0f;

    private boolean fullWidth() {
        return screen == S_HUB || screen == S_ORDERS || screen == S_BUILD || screen == S_SHOP;
    }

    private void shiftBtns(int from, float d) {
        for (int i = from; i < btns.size(); i++) btns.get(i).r.offset(d, 0);
    }
    private float time = 0f;
    private long last = 0L;
    private Btn pressed;

    // data permainan
    private int screen = S_HUB;
    private int money = 500, xp = 0, level = 1;
    private ArrayList<Part> inv = new ArrayList<Part>();
    private Build build = new Build();
    private Order active;
    private final Order[] offers = new Order[3];
    private int tab = 0;
    private Part selected;
    private Result result;
    private final ArrayList<String> brokenNames = new ArrayList<String>();
    private String toast = "";
    private float toastT = 0f;
    private final Random rnd = new Random();
    private Build mine = new Build();
    private boolean mineMode = false;
    private int appsOwned = 0;
    private int osIdx = -1, osBusy = -1;
    private float osT = 0f;
    private boolean minePower = false, orderPower = false, deskMine = true, osBusyMine = true;
    private float bootMine = -1f, bootOrder = -1f;
    private int orderOs = -1;
    private boolean mineMon = false, orderMon = false;
    static final int[] CAT_COL = {0xFF8892B0, 0xFF2E8B57, 0xFF3D7BFF, 0xFFE0A02C, 0xFFB5367A, 0xFF9B59B6, 0xFF16A085, 0xFF33C3E0};
    static final String[] OS_NAME = {"Jendela 11", "Penguin OS", "Jendela 10"};
    static final int[] OS_PRICE = {350, 50, 100}, OS_RAM = {8, 4, 4}, OS_SSD = {256, 120, 120};
    // harga toko naik turun
    private final float[] pm = new float[Model.CATALOG.size()];
    private float priceT = 0f;
    {
        java.util.Arrays.fill(pm, 1f);
    }

    private int price(Part q) {
        return Math.max(5, Math.round(q.price * pm[q.id] / 5f) * 5);
    }

    private void stepPrices() {
        for (int i = 0; i < pm.length; i++) {
            float v = pm[i] + (rnd.nextFloat() - 0.5f) * 0.16f + (1f - pm[i]) * 0.12f;
            pm[i] = Math.max(0.7f, Math.min(1.5f, v));
        }
    }

    private float market = 100f, units = 0f, stockT = 0f, mineAcc = 0f, dustT = 0f, saveT = 0f;
    private final float[] hist = new float[40];
    private int jobIdx = -1;
    private float jobT = 0f;
    static final String[] APP_NAME = {"Dompet Saham", "Penambang Koin", "Freelance Online"};
    static final int[] APP_PRICE = {800, 1500, 500};
    static final String[] JOB_NAME = {"Ketik naskah", "Desain logo", "Render video"};
    static final int[] JOB_SCORE = {20, 60, 110}, JOB_RAM = {4, 8, 16}, JOB_PAY = {200, 600, 1400};
    static final float[] JOB_T = {15f, 25f, 40f};
    private int reputation = 50, lastRepDelta = 0, lastFine = 0;
    private String complaintMsg = null;
    private float testT = 0f;
    private boolean testDone = false;
    private Part cleanPart;
    private float[] bx = new float[0], by = new float[0], br = new float[0];
    private boolean[] bgone = new boolean[0];
    private int blobTotal = 1, cleanStart = 0;

    // ------------------------------------------------------------ gambar
    private final HashMap<String, Bitmap> imgs = new HashMap<>();
    private final Paint ip = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final RectF ir = new RectF();
    private float[] monSpr = new float[4];

    private Bitmap img(String n) {
        if (imgs.containsKey(n)) return imgs.get(n);
        Bitmap b = null;
        try {
            String f = n.startsWith("room_") ? n + ".jpg" : n + ".png";
            java.io.InputStream in = getContext().getAssets().open("img/" + f);
            b = BitmapFactory.decodeStream(in);
            in.close();
        } catch (Exception e) {
            b = null;
        }
        imgs.put(n, b);
        return b;
    }

    // gambar diisi penuh ke kotak
    private boolean pic(Canvas c, String n, float x, float y, float w, float h, int alpha) {
        Bitmap b = img(n);
        if (b == null) return false;
        ip.setAlpha(alpha);
        ir.set(x, y, x + w, y + h);
        c.drawBitmap(b, null, ir, ip);
        return true;
    }

    // gambar dimuat dalam kotak, rasio dijaga, rata tengah
    private boolean fit(Canvas c, String n, float x, float y, float w, float h) {
        Bitmap b = img(n);
        if (b == null) return false;
        float s = Math.min(w / b.getWidth(), h / b.getHeight());
        float dw = b.getWidth() * s, dh = b.getHeight() * s;
        return pic(c, n, x + (w - dw) / 2f, y + (h - dh) / 2f, dw, dh, 255);
    }

    // latar penuh layar, diskalakan menutup seluruh area
    private void cover(Canvas c, String n, int overlay) {
        Bitmap b = img(n);
        if (b == null) return;
        float vw = W + ex;
        float s = Math.max(vw / b.getWidth(), H / (float) b.getHeight());
        float w = b.getWidth() * s, h = b.getHeight() * s;
        pic(c, n, (vw - w) / 2f, (H - h) / 2f, w, h, 255);
        if (overlay != 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(overlay);
            c.drawRect(0, 0, vw, H, p);
        }
    }

    // tombol ikon dengan label di bawahnya
    private void iconBtn(Canvas c, String icon, String label, float x, float y, float sz, int id, boolean on, boolean badge) {
        Btn b = new Btn();
        b.r = new RectF(x, y, x + sz, y + sz + 24);
        b.id = id;
        b.on = on;
        btns.add(b);
        boolean down = pressed != null && pressed.id == id && pressed.on;
        float d = down ? 4f : 0f;
        pic(c, icon, x + d, y + d, sz - 2 * d, sz - 2 * d, on ? 255 : 90);
        text(c, label, x + sz / 2f + 1, y + sz + 19, 15, 0xFF000000, Paint.Align.CENTER, true);
        text(c, label, x + sz / 2f, y + sz + 18, 15, on ? 0xFFFFFFFF : 0xFF9AA0B8, Paint.Align.CENTER, true);
        if (badge) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFE02B3C);
            c.drawCircle(x + sz - 8, y + 10, 13, p);
            text(c, "!", x + sz - 8, y + 17, 20, 0xFFFFFFFF, Paint.Align.CENTER, true);
        }
    }

    private String rarity(Part q) {
        return q.price < 450 ? "b" : (q.price < 1100 ? "a" : "s");
    }

    // kartu komponen: bingkai rarity + gambar + nama
    private void shadowText(Canvas c, String t, float x, float y, float sz, int col, Paint.Align al) {
        text(c, t, x + 1.5f, y + 1.5f, sz, 0xFF000000, al, true);
        text(c, t, x, y, sz, col, al, true);
    }

    // kartu komponen: bingkai rarity + gambar + nama
    private void partCard(Canvas c, Part q, float x, float y, float w, float h, int alpha, String line2) {
        pic(c, "card_" + rarity(q), x, y, w, h, alpha);
        fit(c, "part_" + q.id, x + 0.15f * w, y + 0.2f * h, 0.7f * w, 0.36f * h);
        shadowText(c, q.name, x + w / 2f, y + 0.69f * h, Math.max(11f, Math.min(w * 0.085f, 20f)), 0xFFFFFFFF, Paint.Align.CENTER);
        shadowText(c, line2, x + w / 2f, y + 0.895f * h, Math.max(10f, Math.min(w * 0.075f, 17f)), 0xFFFFFFFF, Paint.Align.CENTER);
    }

    private String face(String client, boolean happy) {
        int h = client == null ? 0 : Math.abs(client.hashCode());
        return "cl_" + "abcd".charAt(h % 4) + (happy ? "_happy" : "_angry");
    }

    public GameView(Context c) {
        super(c);
        for (int i = 0; i < hist.length; i++) hist[i] = 100f;
        load();
        refreshOffers();
    }

    // ------------------------------------------------------------ simpan / muat

    private void save() {
        SharedPreferences.Editor e = getContext().getSharedPreferences("bengkel", Context.MODE_PRIVATE).edit();
        e.putInt("money", money).putInt("xp", xp).putInt("level", level);
        StringBuilder sb = new StringBuilder();
        for (Part q : inv) sb.append(q.id).append(':').append(q.dur).append(':').append(q.dust).append(';');
        e.putString("inv", sb.toString());
        StringBuilder mb = new StringBuilder();
        for (int i = 0; i < Model.NCAT; i++) {
            List<Part> ls = mine.list(i);
            if (ls.isEmpty()) mb.append(-1);
            for (int j = 0; j < ls.size(); j++) mb.append(j > 0 ? "|" : "").append(inv.indexOf(ls.get(j)));
            mb.append(',');
        }
        e.putString("mine", mb.toString());
        e.putInt("rep", reputation).putBoolean("mmon", mineMon).putBoolean("mpow", minePower).putInt("os", osIdx).putInt("apps", appsOwned).putFloat("market", market).putFloat("units", units).putFloat("macc", mineAcc);
        StringBuilder pb2 = new StringBuilder();
        for (float v : pm) pb2.append(v).append(',');
        e.putString("pm", pb2.toString());
        e.putLong("wall", System.currentTimeMillis());
        e.apply();
    }

    private void load() {
        try {
            SharedPreferences sp = getContext().getSharedPreferences("bengkel", Context.MODE_PRIVATE);
            String s = sp.getString("inv", null);
            if (s == null) {
                inv = new ArrayList<Part>(Model.startingInventory());
                return;
            }
            money = sp.getInt("money", 500);
            xp = sp.getInt("xp", 0);
            level = Math.max(1, sp.getInt("level", 1));
            for (String t : s.split(";")) {
                if (t.length() == 0) continue;
                String[] a = t.split(":");
                Part q = Model.CATALOG.get(Integer.parseInt(a[0])).copy();
                q.dur = Integer.parseInt(a[1]);
                if (a.length > 2) q.dust = Integer.parseInt(a[2]);
                inv.add(q);
            }
            boolean hasCool = false;
            for (Part q : inv) if (q.cat == Model.COOL) hasCool = true;
            if (!hasCool) inv.add(Model.CATALOG.get(25).copy());
            appsOwned = sp.getInt("apps", 0);
            osIdx = sp.getInt("os", -1);
            minePower = sp.getBoolean("mpow", false);
            mineMon = sp.getBoolean("mmon", false);
            reputation = sp.getInt("rep", 50);
            market = sp.getFloat("market", 100f);
            String[] pz = sp.getString("pm", "").split(",");
            for (int i = 0; i < pm.length && i < pz.length; i++) {
                try { pm[i] = Float.parseFloat(pz[i]); } catch (Exception ex2) { pm[i] = 1f; }
            }
            units = sp.getFloat("units", 0f);
            mineAcc = sp.getFloat("macc", 0f);
            String ms = sp.getString("mine", "");
            String[] mp = ms.split(",");
            for (int i = 0; i < mp.length && i < Model.NCAT; i++) {
                if (mp[i].length() == 0) continue;
                for (String ks : mp[i].split("\\|")) {
                    int k;
                    try { k = Integer.parseInt(ks); } catch (Exception e3) { continue; }
                    if (k >= 0 && k < inv.size() && inv.get(k).cat == i && !mine.has(inv.get(k))) mine.put(inv.get(k));
                }
            }
            long wall = sp.getLong("wall", 0L);
            if (wall > 0 && (appsOwned & 2) != 0 && pcOn()) {
                float el = Math.min(7200f, (System.currentTimeMillis() - wall) / 1000f);
                if (el > 0) mineAcc += miningRate() * el / 60f;
            }
        } catch (Exception e) {
            inv = new ArrayList<Part>(Model.startingInventory());
            money = 500; xp = 0; level = 1;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        save();
        super.onDetachedFromWindow();
    }

    private float miningRate() {
        if (Model.temp(mine) >= 100f) return 0f;
        return Model.effScore(mine) * (osIdx == 1 ? 0.55f : 0.5f);
    }

    private boolean pcOn() {
        return minePower && osIdx >= 0 && Model.issues(mine).isEmpty();
    }

    private void tick(float dt) {
        boolean on = pcOn();
        if (minePower && !Model.issues(mine).isEmpty()) minePower = false;
        if (orderPower && !Model.issues(build).isEmpty()) orderPower = false;
        if (bootMine >= 0f) {
            bootMine += dt;
            if (bootMine >= 2f) { bootMine = -1f; minePower = true; save(); }
        }
        if (bootOrder >= 0f) {
            bootOrder += dt;
            if (bootOrder >= 2f) { bootOrder = -1f; orderPower = true; }
        }
        if (osBusy >= 0) {
            osT += dt;
            if (osT >= 3.5f) {
                if (osBusyMine) osIdx = osBusy; else orderOs = osBusy;
                say(OS_NAME[osBusy] + " terpasang");
                osBusy = -1;
                save();
            }
        }
        priceT += dt;
        if (priceT >= 40f) {
            priceT = 0f;
            stepPrices();
        }
        stockT += dt;
        while (stockT >= 1.5f) {
            stockT -= 1.5f;
            market *= 1f + (rnd.nextFloat() - 0.5f) * 0.12f + 0.002f;
            market = Math.max(40f, Math.min(400f, market));
            System.arraycopy(hist, 1, hist, 0, hist.length - 1);
            hist[hist.length - 1] = market;
        }
        if (on && (appsOwned & 2) != 0) {
            mineAcc += miningRate() * dt / 60f;
            dustT += dt;
            if (dustT >= 90f) {
                dustT = 0f;
                for (Part q : mine.all()) q.dust = Math.min(100, q.dust + 1);
            }
        }
        if (jobIdx >= 0) {
            if (!on) {
                jobIdx = -1;
            } else {
                jobT += dt;
                if (jobT >= JOB_T[jobIdx]) {
                    money += JOB_PAY[jobIdx];
                    say("Pekerjaan selesai: +Rp " + fmt(JOB_PAY[jobIdx]));
                    jobIdx = -1;
                    save();
                }
            }
        }
        saveT += dt;
        if (saveT >= 10f) {
            saveT = 0f;
            save();
        }
    }

    private void refreshOffers() {
        for (int i = 0; i < offers.length; i++) {
            Order o = Model.makeOrder(rnd, level);
            ArrayList<Integer> ok = new ArrayList<Integer>();
            for (int k = 0; k < 3; k++) if (OS_RAM[k] <= o.minRam && OS_SSD[k] <= o.minSsd) ok.add(k);
            o.os = ok.get(rnd.nextInt(ok.size()));
            offers[i] = o;
        }
    }

    public boolean onBack() {
        if (screen == S_HUB) return false;
        if (screen == S_RESULT || screen == S_TEST) return true;
        if (screen == S_APPS) { screen = S_DESK; return true; }
        if (screen == S_DESK) { screen = S_BUILD; mineMode = deskMine; return true; }
        if (screen == S_BUILD && buildPick) { buildPick = false; selected = null; return true; }
        if (screen == S_CLEAN && cleanPart != null) { finishClean(); return true; }
        screen = S_HUB;
        return true;
    }

    // ----------------------------------------------------------------- bantu

    private static String fmt(int n) {
        String s = Integer.toString(Math.abs(n));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) sb.append('.');
            sb.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + sb;
    }

    private void say(String s) {
        toast = s;
        toastT = 2.2f;
    }

    private void text(Canvas c, String s, float x, float y, float size, int col, Paint.Align al, boolean bold) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        p.setTextSize(size);
        p.setTextAlign(al);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.drawText(s, x, y, p);
    }

    private void panel(Canvas c, float x, float y, float w, float h, int fill, int stroke) {
        rf.set(x, y, x + w, y + h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        c.drawRoundRect(rf, 14, 14, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(stroke);
        c.drawRoundRect(rf, 14, 14, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void button(Canvas c, float x, float y, float w, float h, String label, int id, boolean on, int col) {
        Btn b = new Btn();
        b.r = new RectF(x, y, x + w, y + h);
        b.id = id;
        b.on = on;
        btns.add(b);
        boolean down = pressed != null && pressed.id == id && pressed.on;
        int fill = on ? col : 0xFF3A3F55;
        if (down) fill = Color.rgb(Math.max(0, Color.red(fill) - 40), Math.max(0, Color.green(fill) - 40), Math.max(0, Color.blue(fill) - 40));
        panel(c, x, y, w, h, fill, on ? 0xFFFFFFFF : 0xFF666C88);
        float fs = h > 50 ? 26f : 20f;
        text(c, label, x + w / 2f, y + h / 2f + fs * 0.35f, fs, on ? 0xFFFFFFFF : 0xFF9AA0B8, Paint.Align.CENTER, true);
    }

    private void poly(Canvas c, int col, float... pts) {
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawPath(path, p);
    }

    private void isoBox(Canvas c, float x, float y, float hw, float hd, float h, int top, int left, int right) {
        poly(c, left, x - hw, y - h, x, y - h + hd, x, y + hd, x - hw, y);
        poly(c, right, x, y - h + hd, x + hw, y - h, x + hw, y, x, y + hd);
        poly(c, top, x, y - h - hd, x + hw, y - h, x, y - h + hd, x - hw, y - h);
    }

    private void background(Canvas c) {
        p.setShader(new LinearGradient(0, 0, 0, H, 0xFF0B1038, 0xFF1B1F5E, Shader.TileMode.CLAMP));
        c.drawRect(-400, -200, W + ex + 400, H + 200, p);
        p.setShader(null);
        if (screen == S_BUILD) cover(c, "bg_rakit", 0x66000614);
        else if (screen == S_SHOP) cover(c, "bg_toko", 0x22000000);
        else if (screen == S_ORDERS) cover(c, "bg_order", 0x55000614);
        else if (screen == S_DESK) cover(c, "bg_meja", 0x33000000);
    }

    // ------------------------------------------------------------------ gambar

    @Override
    protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        time += dt;
        if (toastT > 0) toastT -= dt;
        tick(dt);
        if (screen == S_TEST) {
            testT += dt;
            if (testT >= 4.2f && !testDone) finishTest();
        }

        sc = Math.min(getWidth() / (float) W, getHeight() / (float) H);
        ox = 0f;
        oy = (getHeight() - H * sc) / 2f;
        ex = Math.max(0f, getWidth() / sc - W);
        c.drawColor(0xFF05071C);
        c.save();
        c.translate(ox, oy);
        c.scale(sc, sc);
        btns.clear();
        background(c);
        boolean full = fullWidth();
        if (!full) c.translate(ex / 2f, 0);
        switch (screen) {
            case S_ORDERS: drawOrders(c); break;
            case S_BUILD: drawBuild(c); break;
            case S_SHOP: drawShop(c); break;
            case S_RESULT: drawResult(c); break;
            case S_CLEAN: drawClean(c); break;
            case S_TEST: drawTest(c); break;
            case S_APPS: drawApps(c); break;
            case S_DESK: drawDesk(c); break;
            default: drawHub(c); break;
        }
        if (!full) c.translate(-ex / 2f, 0);
        if (toastT > 0) {
            panel(c, (W + ex) / 2f - 260, 640, 520, 54, 0xEE2B1B4F, 0xFFB98CFF);
            text(c, toast, (W + ex) / 2f, 675, 24, 0xFFFFFFFF, Paint.Align.CENTER, true);
        }
        c.restore();
        postInvalidateOnAnimation();
    }

    private void topBar(Canvas c) {
        panel(c, 16, 12, 360, 44, 0xAA10163F, 0xFF4A55A0);
        text(c, "Lv " + level, 34, 43, 24, 0xFFFFD84A, Paint.Align.LEFT, true);
        int need = level * 100;
        rf.set(100, 26, 250, 42);
        p.setColor(0xFF2A3070);
        c.drawRoundRect(rf, 8, 8, p);
        rf.set(100, 26, 100 + 150f * xp / need, 42);
        p.setColor(0xFF55C8FF);
        c.drawRoundRect(rf, 8, 8, p);
        text(c, xp + "/" + need, 262, 41, 18, 0xFFCCD4FF, Paint.Align.LEFT, false);
        panel(c, 650, 12, 150, 44, 0xAA10163F, 0xFF4A55A0);
        fit(c, "ic_star", 656, 16, 36, 36);
        text(c, "Rep " + reputation, 698, 43, 24, reputation >= 50 ? 0xFF55C8FF : 0xFFFFB04A, Paint.Align.LEFT, true);
        panel(c, 390, 12, 250, 44, 0xAA10163F, 0xFF4A55A0);
        fit(c, "ic_coin", 396, 16, 36, 36);
        text(c, "Rp " + fmt(money), 440, 43, 26, 0xFF7CFF9B, Paint.Align.LEFT, true);
    }

    private void drawHub(Canvas c) {
        float rs = 1.05f;
        float rl = (W + ex) / 2f - W * rs / 2f, rt = H / 2f - H * rs / 2f;
        Bitmap rb = img("room_1");
        if (rb != null) {
            ip.setAlpha(255);
            // sisi kiri dan kanan diisi warna tepi gambar agar tidak ada bidang kosong
            ir.set(0, 0, rl + 1, H);
            c.drawBitmap(rb, new Rect(0, 0, 1, rb.getHeight()), ir, ip);
            ir.set(rl + W * rs - 1, 0, W + ex, H);
            c.drawBitmap(rb, new Rect(rb.getWidth() - 1, 0, rb.getWidth(), rb.getHeight()), ir, ip);
            pic(c, "room_1", rl, rt, W * rs, H * rs, 255);
        } else {
            poly(c, 0xFF3B1E4A, 640, 330, 920, 470, 640, 610, 360, 470);
        }
        topBar(c);

        // kartu order aktif
        if (active != null) {
            panel(c, 16, 76, 330, 130, 0xCC2B1B4F, 0xFFB98CFF);
            text(c, "ORDER AKTIF", 32, 104, 18, 0xFFB98CFF, Paint.Align.LEFT, true);
            text(c, active.client + " - " + active.title, 32, 134, 24, 0xFFFFFFFF, Paint.Align.LEFT, true);
            text(c, "Hadiah Rp " + fmt(active.reward), 32, 166, 22, 0xFF7CFF9B, Paint.Align.LEFT, false);
            text(c, "Ketuk ikon RAKIT untuk mulai", 32, 192, 18, 0xFFCCD4FF, Paint.Align.LEFT, false);
        } else {
            panel(c, 16, 76, 330, 70, 0xCC10163F, 0xFF4A55A0);
            text(c, "Belum ada order. Ketuk ikon ORDER.", 32, 119, 22, 0xFFCCD4FF, Paint.Align.LEFT, false);
        }

        float bx = 20, by = H - 126, bs = 88, bg2 = 14;
        iconBtn(c, "ib_rakit", "RAKIT", bx, by, bs, B_BUILD, active != null, active != null);
        iconBtn(c, "ib_toko", "TOKO", bx + (bs + bg2), by, bs, B_SHOP, true, false);
        iconBtn(c, "ib_order", "ORDER", bx + 2 * (bs + bg2), by, bs, B_ORDERS, true, active == null);
        iconBtn(c, "ib_tas", "PC SAYA", bx + 3 * (bs + bg2), by, bs, B_MYPC, true, false);
        iconBtn(c, "ib_kuas", "BERSIHKAN", bx + 4 * (bs + bg2), by, bs, B_CLEAN, true, false);
        Btn mb = new Btn();
        mb.r = new RectF(rl + 520 * rs, rt + 240 * rs, rl + 625 * rs, rt + 320 * rs);
        mb.id = B_MON;
        mb.on = Model.issues(mine).isEmpty();
        btns.add(mb);
        text(c, "Bengkel PC  (prototipe)", W + ex - 20, H - 18, 18, 0x88FFFFFF, Paint.Align.RIGHT, false);
    }

    private int diff(Order o) {
        return o.minScore < 30 ? 1 : (o.minScore < 60 ? 2 : 3);
    }

    private void drawOrders(Canvas c) {
        float vw = W + ex;
        // panel gelap untuk daftar di kiri
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA050A1E);
        c.drawRect(0, 0, 366, H, p);
        topBar(c);
        if (ordSel < 0 || ordSel > 2) ordSel = 0;
        for (int i = 0; i < 3; i++) {
            Order o = offers[i];
            float x = 12, y = 76 + i * 150, w = 330, h = 136;
            boolean sel = i == ordSel;
            Btn b = new Btn();
            b.r = new RectF(x, y, x + w, y + h);
            b.id = B_OSEL + i;
            b.on = true;
            btns.add(b);
            panel(c, x, y, w, h, sel ? 0xEE3B47B8 : 0xCC161C55, sel ? 0xFFFFFFFF : 0xFF4A55A0);
            fit(c, face(o.client, true), x + 10, y + 10, 84, h - 20);
            text(c, o.client, x + 104, y + 38, 24, sel ? 0xFFFFD84A : 0xFFDDE4FF, Paint.Align.LEFT, true);
            text(c, o.title, x + 104, y + 66, 17, 0xFFFFFFFF, Paint.Align.LEFT, false);
            fit(c, "ic_star", x + 104, y + 88, 32, 32);
            text(c, "x" + diff(o), x + 142, y + 112, 20, 0xFFFFD84A, Paint.Align.LEFT, true);
            text(c, "Rp " + fmt(o.reward), x + w - 14, y + 112, 20, 0xFF7CFF9B, Paint.Align.RIGHT, true);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2A3070);
            c.drawCircle(x + w - 22, y + 24, 16, p);
            text(c, "" + (i + 1), x + w - 22, y + 31, 20, 0xFFFFFFFF, Paint.Align.CENTER, true);
        }
        Order o = offers[ordSel];
        float dx = 392, dw = vw - dx - 24;
        // avatar dalam bingkai
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA0A0F2A);
        rf.set(dx, 84, dx + 130, 244);
        c.drawRoundRect(rf, 18, 18, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(0xFFB98CFF);
        c.drawRoundRect(rf, 18, 18, p);
        p.setStyle(Paint.Style.FILL);
        fit(c, face(o.client, true), dx + 6, 90, 118, 148);
        text(c, o.client, dx + 152, 116, 34, 0xFFFFFFFF, Paint.Align.LEFT, true);
        text(c, "Salam,", dx + 152, 152, 22, 0xFFFFFFFF, Paint.Align.LEFT, true);
        text(c, "Saya menghubungi Anda untuk merakit " + o.title + ".", dx + 152, 192, 21, 0xFFFFFFFF, Paint.Align.LEFT, true);
        text(c, "Pastikan semua syarat di bawah ini terpenuhi.", dx + 152, 222, 19, 0xFFCCD4FF, Paint.Align.LEFT, false);
        // syarat
        String[] rq = {
            "Skor performa PC harus >= " + o.minScore,
            "RAM total >= " + o.minRam + " GB",
            "Penyimpanan total >= " + (o.minSsd >= 1000 ? "1 TB" : o.minSsd + " GB"),
            o.needGpu ? "Wajib memakai kartu grafis" : "Kartu grafis tidak diperlukan",
            "Sistem operasi: " + OS_NAME[o.os]
        };
        for (int i = 0; i < rq.length; i++) {
            float y = 268 + i * 56;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC050A1E);
            rf.set(dx, y, dx + Math.min(dw, 640), y + 46);
            c.drawRoundRect(rf, 8, 8, p);
            fit(c, i == 0 ? "u_search" : "slot_" + (i == 1 ? 3 : i == 2 ? 6 : i == 3 ? 4 : 0), dx + 6, y + 3, 40, 40);
            text(c, rq[i], dx + 58, y + 31, 21, 0xFFFFFFFF, Paint.Align.LEFT, true);
        }
        fit(c, "ic_coin", dx, 560, 40, 40);
        text(c, "Hadiah Rp " + fmt(o.reward), dx + 50, 590, 28, 0xFF7CFF9B, Paint.Align.LEFT, true);
        button(c, vw - 24 - 220 - 20 - 220, 640, 220, 56, "TOLAK", B_REJECT, true, 0xFFC62828);
        button(c, vw - 24 - 220, 640, 220, 56, active == null ? "TERIMA" : "ADA ORDER", B_ACCEPT + ordSel, active == null, 0xFF1FA85A);
        button(c, 12, 640, 160, 56, "KEMBALI", B_BACK, true, 0xFF4A55A0);
    }

    private String partLine(Part q) {
        return q.name + "  -  " + q.info();
    }

    private void drawTower(Canvas c, Build bd, float x, float y, boolean pw, boolean booting) {
        float w = 170, h = 300;
        boolean hasCase = bd.slot[Model.CASE] != null;
        Bitmap tb = img("tower");
        float tw = tb != null ? tb.getWidth() * h / tb.getHeight() : w;
        float tx = x + w / 2f - tw / 2f;
        if (tb != null) {
            pic(c, "tower", tx, y, tw, h, hasCase ? 255 : 90);
        } else {
            panel(c, x, y, w, h, hasCase ? 0xFF1D2250 : 0x661D2250, hasCase ? 0xFF8892B0 : 0xFF555A7A);
            rf.set(x + 14, y + 62, x + w - 14, y + h - 16);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0A0D26);
            c.drawRoundRect(rf, 8, 8, p);
        }
        int[] rows = {Model.MOBO, Model.CPU, Model.RAM, Model.GPU, Model.PSU, Model.SSD, Model.COOL};
        float rh = (h - 78 - 16) / rows.length;
        for (int i = 0; i < rows.length; i++) {
            int k = rows[i];
            float ry = y + 70 + i * rh;
            Part q = bd.slot[k];
            rf.set(x + 22, ry + 2, x + w - 22, ry + rh - 2);
            if (tb != null) rf.set(tx + 14, ry + 2, tx + 0.58f * tw, ry + rh - 2);
            if (q != null) {
                p.setColor((tb != null ? 0xCC000000 : 0xFF000000) | (CAT_COL[k] & 0xFFFFFF));
                c.drawRoundRect(rf, 5, 5, p);
                if (tb != null) fit(c, "part_" + q.id, rf.left + 1, rf.top, rf.height(), rf.height());
                text(c, Model.CAT_NAME[k] + (bd.count(k) > 1 ? " x" + bd.count(k) : ""), rf.left + (tb != null ? rf.height() + 4 : 8), ry + rh / 2f + 5, 14, 0xFFFFFFFF, Paint.Align.LEFT, true);
                if (pw && k == Model.COOL) {
                    p.setColor(0xFFFFFFFF);
                    c.drawCircle(x + w - 40, ry + rh / 2f, 6 + (float) Math.sin(time * 12f) * 1.5f, p);
                }
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.5f);
                p.setColor(0xFF444A70);
                c.drawRoundRect(rf, 5, 5, p);
                p.setStyle(Paint.Style.FILL);
                text(c, Model.CAT_NAME[k], rf.left + 8, ry + rh / 2f + 5, 14, 0xFF6A7098, Paint.Align.LEFT, false);
            }
        }
        // tombol daya
        float cx = x + w / 2f, cy = y + 30;
        if (tb != null) {
            cx = tx + 0.845f * tw;
            cy = y + 0.264f * h;
        }
        boolean blink = booting && ((int) (time * 6f) % 2 == 0);
        if (tb != null) {
            if (pw || blink) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(pw ? 0x6655FF99 : 0x66FFD84A);
                c.drawCircle(cx, cy, 14, p);
            }
            Btn b0 = new Btn();
            b0.r = new RectF(cx - 36, cy - 34, cx + 36, cy + 34);
            b0.id = B_PWR;
            b0.on = true;
            btns.add(b0);
            text(c, "TOWER PC", x + w / 2f, y + h + 12, 16, 0xFF9AA0B8, Paint.Align.CENTER, true);
            return;
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
        p.setColor(pw ? 0xFF55FF99 : (blink ? 0xFFFFD84A : 0xFF666C88));
        c.drawCircle(cx, cy, 17, p);
        c.drawLine(cx, cy - 11, cx, cy - 2, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(pw ? 0xFF55FF99 : 0xFF333850);
        c.drawCircle(x + w - 24, cy, 5, p);
        Btn b = new Btn();
        b.r = new RectF(cx - 30, cy - 26, cx + 30, cy + 26);
        b.id = B_PWR;
        b.on = true;
        btns.add(b);
        text(c, "TOWER PC", x + w / 2f, y + h + 12, 16, 0xFF9AA0B8, Paint.Align.CENTER, true);
    }

    private void drawMonitorSmall(Canvas c, Build bd, float x, float y, boolean mon, boolean pw, int os) {
        float w = 235, h = 165;
        boolean spr = img("monitor") != null;
        float sx = x + 10, sy = y + 10, sw = w - 20, sh = h - 44;
        if (spr) {
            float mw = 215, mh = mw * 300f / 312f;
            float mx = x + 10, my = y - 6;
            sx = mx + 0.065f * mw; sy = my + 0.07f * mh; sw = 0.865f * mw; sh = 0.665f * mh;
            monSpr = new float[]{mx, my, mw, mh};
            pic(c, "monitor", mx, my, mw, mh, 255);
        } else {
            panel(c, x, y, w, h, 0xFF11152F, 0xFF8892B0);
        }
        c.save();
        if (spr) {
            path.reset();
            path.moveTo(monSpr[0] + 0.065f * monSpr[2], monSpr[1] + 0.07f * monSpr[3]);
            path.lineTo(monSpr[0] + 0.93f * monSpr[2], monSpr[1] + 0.14f * monSpr[3]);
            path.lineTo(monSpr[0] + 0.925f * monSpr[2], monSpr[1] + 0.735f * monSpr[3]);
            path.lineTo(monSpr[0] + 0.065f * monSpr[2], monSpr[1] + 0.69f * monSpr[3]);
            path.close();
            c.clipPath(path);
        }
        if (!mon) {
            p.setColor(0xFF000000);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
        } else if (!pw) {
            p.setColor(0xFF0A1030);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "NO SIGNAL", sx + sw / 2f, sy + sh / 2f + 6, 20, 0xFF8892B0, Paint.Align.CENTER, true);
        } else {
            p.setShader(new LinearGradient(sx, sy, sx + sw, sy + sh, 0xFF1B3A9A, 0xFF7A3CFF, Shader.TileMode.CLAMP));
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            p.setShader(null);
            text(c, os >= 0 ? OS_NAME[os] : "tanpa OS", sx + sw / 2f, sy + sh / 2f + 6, 18, 0xFFFFFFFF, Paint.Align.CENTER, true);
        }
        c.restore();
        Btn sb = new Btn();
        sb.r = new RectF(sx, sy, sx + sw, sy + sh);
        sb.id = B_MON;
        sb.on = true;
        btns.add(sb);
        // tombol daya monitor
        float cx = x + w - 24, cy = y + h - 17;
        if (spr) { cx = monSpr[0] + 0.89f * monSpr[2]; cy = monSpr[1] + 0.82f * monSpr[3]; }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(mon ? 0xFF55FF99 : 0xFF666C88);
        c.drawCircle(cx, cy, 9, p);
        c.drawLine(cx, cy - 6, cx, cy - 1, p);
        p.setStyle(Paint.Style.FILL);
        Btn pb = new Btn();
        pb.r = new RectF(cx - 24, cy - 18, cx + 24, cy + 18);
        pb.id = B_MPWR;
        pb.on = true;
        btns.add(pb);
        if (!spr) {
            p.setColor(0xFF2A3070);
            c.drawRect(x + w / 2f - 14, y + h, x + w / 2f + 14, y + h + 24, p);
            c.drawRect(x + w / 2f - 46, y + h + 24, x + w / 2f + 46, y + h + 32, p);
        }
        text(c, "MONITOR", x + w / 2f, y + h + 54, 16, 0xFF9AA0B8, Paint.Align.CENTER, true);
    }

    private void req3(Canvas c, String s, float x, float y, boolean ok) {
        text(c, ok ? "[v]" : "[ ]", x, y, 17, ok ? 0xFF55FF99 : 0xFFFF6B6B, Paint.Align.LEFT, true);
        text(c, s, x + 32, y, 17, 0xFFDDE4FF, Paint.Align.LEFT, false);
    }

    private void drawBuild(Canvas c) {
        if (buildPick) drawBuildPick(c);
        else drawBuildRing(c);
    }

    private void drawBuildRing(Canvas c) {
        Build bd = cur();
        boolean pw = mineMode ? minePower : orderPower;
        boolean booting = (mineMode ? bootMine : bootOrder) >= 0f;
        float vw = W + ex, cx = vw / 2f;
        topBar(c);
        text(c, mineMode ? "PC SAYA" : "RAKIT ORDER", 830, 44, 26, mineMode ? 0xFFFF7BC0 : 0xFFB98CFF, Paint.Align.LEFT, true);
        // tower di tengah
        boolean hasCase = bd.slot[Model.CASE] != null;
        Bitmap tb = img("tower");
        float th = 370, ty = 130;
        float tw = tb != null ? tb.getWidth() * th / tb.getHeight() : 220;
        float tx = cx - tw / 2f;
        pic(c, "tower", tx, ty, tw, th, hasCase ? 255 : 90);
        float tHot = Model.temp(bd);
        if (pw && tHot >= 85f && tHot < 900f) {
            for (int k = 0; k < 3; k++) {
                float ph = (time * 0.45f + k / 3f) % 1f;
                pic(c, "fx_smoke_" + (k * 2), tx + 30 + k * 60, ty - ph * 80, 80, 100, (int) (220 * (1f - ph)));
            }
        }
        // tombol daya
        float pcx = tx + 0.845f * tw, pcy = ty + 0.264f * th;
        boolean blink = booting && ((int) (time * 6f) % 2 == 0);
        if (pw || blink) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(pw ? 0x6655FF99 : 0x66FFD84A);
            c.drawCircle(pcx, pcy, 16, p);
        }
        Btn pb = new Btn();
        pb.r = new RectF(pcx - 36, pcy - 34, pcx + 36, pcy + 34);
        pb.id = B_PWR;
        pb.on = true;
        btns.add(pb);
        text(c, pw ? "PC menyala" : (booting ? "Booting..." : "PC mati"), cx, ty + th + 26, 20, pw ? 0xFF55FF99 : 0xFF9AA0B8, Paint.Align.CENTER, true);
        // slot melengkung di kiri dan kanan
        int[] left = {Model.CASE, Model.MOBO, Model.CPU, Model.COOL};
        int[] right = {Model.RAM, Model.GPU, Model.SSD, Model.PSU};
        float[] off = {0f, 40f, 70f, 0f};
        float sz = 104f;
        for (int side = 0; side < 2; side++) {
            for (int r = 0; r < 4; r++) {
                int k = side == 0 ? left[r] : right[r];
                float x = side == 0 ? cx - tw / 2f - 34 - sz - off[r] : cx + tw / 2f + 34 + off[r];
                float y = 82 + r * 114;
                Btn b = new Btn();
                b.r = new RectF(x, y, x + sz, y + sz);
                b.id = B_TAB + k;
                b.on = true;
                btns.add(b);
                boolean done = bd.slot[k] != null;
                fit(c, "slot_" + k, x, y, sz, sz);
                if (done) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3f);
                    p.setColor(0xFF55FF99);
                    rf.set(x + 6, y + 6, x + sz - 6, y + sz - 6);
                    c.drawRoundRect(rf, 22, 22, p);
                    p.setStyle(Paint.Style.FILL);
                }
                if (k == Model.RAM || k == Model.SSD || k == Model.GPU) {
                    text(c, bd.count(k) + "/" + Model.capacity(bd, k), x + sz - 14, y + 22, 18, 0xFFFFC04A, Paint.Align.RIGHT, true);
                } else if (done) {
                    text(c, "\u2713", x + sz - 18, y + 24, 20, 0xFF55FF99, Paint.Align.CENTER, true);
                }
                text(c, Model.CAT_NAME[k], side == 0 ? x - 8 : x + sz + 8, y + sz / 2f + 6, 18, 0xFFFFFFFF, side == 0 ? Paint.Align.RIGHT : Paint.Align.LEFT, true);
            }
        }
        // info di bawah
        int watts = Model.totalWatts(bd);
        Part psu = bd.slot[Model.PSU];
        float tp = Model.temp(bd);
        float chipW = 190f, chipY = 560;
        String[] chips = {
            "Skor " + Model.effScore(bd),
            watts + " W / " + (psu == null ? 0 : psu.val) + " W",
            "Suhu " + (tp > 900 ? "-" : Math.round(tp) + "\u00B0C")
        };
        int[] ccol = {0xFFFFFFFF, (psu != null && watts > psu.val) ? 0xFFFF6B6B : 0xFFFFFFFF, tp >= 100 ? 0xFFFF6B6B : (tp >= 85 ? 0xFFFFB04A : 0xFF55FF99)};
        for (int i = 0; i < 3; i++) {
            float x = cx - 1.5f * chipW - 12 + i * (chipW + 12);
            panel(c, x, chipY, chipW, 44, 0xDD0A0F2A, 0xFF4A55A0);
            text(c, chips[i], x + chipW / 2f, chipY + 30, 21, ccol[i], Paint.Align.CENTER, true);
        }
        List<String> iss = Model.issues(bd);
        String st = !iss.isEmpty() ? iss.get(0) : (pw ? "Siap" : "Siap dinyalakan");
        text(c, st, cx, chipY + 76, 19, !iss.isEmpty() ? 0xFFFF9B6B : 0xFF55FF99, Paint.Align.CENTER, true);
        if (!mineMode && active != null) {
            String rq = "Syarat: skor " + Model.effScore(bd) + "/" + active.minScore + "   RAM " + bd.sum(Model.RAM) + "/" + active.minRam
                    + "   SSD " + bd.sum(Model.SSD) + "/" + active.minSsd + "   OS " + (orderOs == active.os ? "ok" : "belum");
            text(c, rq, cx, 100, 18, 0xFFFFD84A, Paint.Align.CENTER, true);
        }
        // tombol bawah
        button(c, 16, 640, 160, 56, "KEMBALI", B_BACK, true, 0xFF4A55A0);
        button(c, vw - 16 - 200 - 12 - 200, 640, 200, 56, "MONITOR", B_MON, true, 0xFF2B7BFF);
        if (mineMode) button(c, vw - 216, 640, 200, 56, "TOKO", B_SHOP, true, 0xFFE0782C);
        else button(c, vw - 216, 640, 200, 56, "KIRIM PC", B_SEND, iss.isEmpty() && active != null, 0xFF1FA85A);
    }

    private void drawBuildPick(Canvas c) {
        Build bd = cur();
        boolean pw = mineMode ? minePower : orderPower;
        boolean booting = (mineMode ? bootMine : bootOrder) >= 0f;
        float vw = W + ex;
        topBar(c);
        text(c, mineMode ? "PC SAYA" : "RAKIT ORDER", 830, 44, 26, mineMode ? 0xFFFF7BC0 : 0xFFB98CFF, Paint.Align.LEFT, true);

        // kiri: slot, menampilkan komponen yang terpasang
        for (int i = 0; i < Model.NCAT; i++) {
            boolean sel = i == tab;
            float tx0 = 12 + (i % 2) * 104, ty0 = 76 + (i / 2) * 134;
            Btn b = new Btn();
            b.r = new RectF(tx0, ty0, tx0 + 96, ty0 + 126);
            b.id = B_TAB + i;
            b.on = true;
            btns.add(b);
            Part first = bd.slot[i];
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC0A0F2A);
            rf.set(tx0, ty0, tx0 + 96, ty0 + 126);
            c.drawRoundRect(rf, 14, 14, p);
            if (first != null) fit(c, "part_" + first.id, tx0 + 6, ty0 + 8, 84, 84);
            else fit(c, "slot_" + i, tx0 + 4, ty0 + 6, 88, 88);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sel ? 5f : 3f);
            p.setColor(sel ? 0xFFFFFFFF : (first != null ? 0xFF55FF99 : 0xFF3A4170));
            c.drawRoundRect(rf, 14, 14, p);
            p.setStyle(Paint.Style.FILL);
            if (i == Model.RAM || i == Model.SSD || i == Model.GPU) {
                shadowText(c, bd.count(i) + "/" + Model.capacity(bd, i), tx0 + 90, ty0 + 24, 17, 0xFFFFC04A, Paint.Align.RIGHT);
            }
            shadowText(c, Model.CAT_NAME[i], tx0 + 48, ty0 + 116, 15, 0xFFFFFFFF, Paint.Align.CENTER);
        }

        // kanan: panel komponen
        float pwid = Math.min(470f, Math.max(380f, vw * 0.3f));
        float px = vw - 12 - pwid;
        panel(c, px, 66, pwid, 574, 0xDD0A0F2A, 0xFF4A55A0);
        fit(c, "slot_" + tab, px + 12, 74, 52, 52);
        boolean multi = tab == Model.RAM || tab == Model.SSD || tab == Model.GPU;
        text(c, Model.CAT_NAME[tab] + (multi ? "   " + bd.count(tab) + "/" + Model.capacity(bd, tab) : ""), px + 74, 108, 26, 0xFFFFFFFF, Paint.Align.LEFT, true);
        ArrayList<Part> list = invOf(tab);
        float cwd = (pwid - 32 - 16) / 3f, chd = cwd * 1.32f;
        for (int i = 0; i < list.size() && i < 6; i++) {
            Part q = list.get(i);
            float x = px + 16 + (i % 3) * (cwd + 8), y = 140 + (i / 3) * (chd + 10);
            boolean fit = Model.fits(bd, q);
            boolean in = bd.has(q);
            boolean lock = isLocked(q);
            Btn b = new Btn();
            b.r = new RectF(x, y, x + cwd, y + chd);
            b.id = B_ROW + i;
            b.on = true;
            btns.add(b);
            String l2 = in ? "terpasang" : lock ? "dipakai" : q.dur + "%";
            partCard(c, q, x, y, cwd, chd, (fit || in) ? 255 : 120, l2);
            if (q == selected || in || !fit) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4f);
                p.setColor(q == selected ? 0xFFFFFFFF : (in ? 0xFF55FF99 : 0xFFFF6B6B));
                rf.set(x - 2, y - 2, x + cwd + 2, y + chd + 2);
                c.drawRoundRect(rf, 12, 12, p);
                p.setStyle(Paint.Style.FILL);
            }
            if (!fit) shadowText(c, "tidak cocok", x + cwd / 2f, y + 0.16f * chd, 12, 0xFFFF9B9B, Paint.Align.CENTER);
        }
        if (list.isEmpty()) text(c, "Kosong. Beli di TOKO.", px + 20, 190, 22, 0xFF9AA0B8, Paint.Align.LEFT, false);
        button(c, vw - 12 - 120, 12, 120, 44, "KEMBALI", B_BACK, true, 0xFF2B7BFF);

        // tengah: tower
        float mx0 = 224, mx1 = px - 12;
        float cx = (mx0 + mx1) / 2f;
        boolean hasCase = bd.slot[Model.CASE] != null;
        Bitmap tb = img("tower");
        float th = 340, ty = 80;
        float tw = tb != null ? tb.getWidth() * th / tb.getHeight() : 200;
        float tx = cx - tw / 2f;
        pic(c, "tower", tx, ty, tw, th, hasCase ? 255 : 90);
        // komponen yang terpasang tampil sebagai kotak kecil di jendela tower
        int[] rows = {Model.MOBO, Model.CPU, Model.RAM, Model.GPU, Model.PSU, Model.SSD, Model.COOL};
        float rh = 34f;
        for (int i = 0; i < rows.length; i++) {
            int k = rows[i];
            Part q = bd.slot[k];
            if (q == null) continue;
            float ry = ty + 0.2f * th + i * (rh + 4f);
            rf.set(tx + 0.07f * tw, ry, tx + 0.57f * tw, ry + rh);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC000000 | (CAT_COL[k] & 0xFFFFFF));
            c.drawRoundRect(rf, 6, 6, p);
            fit(c, "part_" + q.id, rf.left + 2, rf.top, rh, rh);
            text(c, Model.CAT_NAME[k] + (bd.count(k) > 1 ? " x" + bd.count(k) : ""), rf.left + rh + 6, ry + rh / 2f + 5, 14, 0xFFFFFFFF, Paint.Align.LEFT, true);
        }
        float tHot = Model.temp(bd);
        if (pw && tHot >= 85f && tHot < 900f) {
            for (int k = 0; k < 3; k++) {
                float ph = (time * 0.45f + k / 3f) % 1f;
                pic(c, "fx_smoke_" + (k * 2), tx + 20 + k * 50, ty - ph * 70, 70, 90, (int) (220 * (1f - ph)));
            }
        }
        float pcx = tx + 0.845f * tw, pcy = ty + 0.264f * th;
        boolean blink = booting && ((int) (time * 6f) % 2 == 0);
        if (pw || blink) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(pw ? 0x6655FF99 : 0x66FFD84A);
            c.drawCircle(pcx, pcy, 14, p);
        }
        Btn pbt = new Btn();
        pbt.r = new RectF(pcx - 32, pcy - 30, pcx + 32, pcy + 30);
        pbt.id = B_PWR;
        pbt.on = true;
        btns.add(pbt);

        // chip skor, daya, suhu
        int watts = Model.totalWatts(bd);
        Part psu = bd.slot[Model.PSU];
        float tp = Model.temp(bd);
        String[] chips = {
            "Skor " + Model.effScore(bd),
            watts + " W / " + (psu == null ? 0 : psu.val) + " W",
            "Suhu " + (tp > 900 ? "-" : Math.round(tp) + "\u00B0C")
        };
        int[] ccol = {0xFFFFFFFF, (psu != null && watts > psu.val) ? 0xFFFF6B6B : 0xFFFFFFFF, tp >= 100 ? 0xFFFF6B6B : (tp >= 85 ? 0xFFFFB04A : 0xFF55FF99)};
        float chipW = Math.min(150f, (mx1 - mx0 - 24) / 3f);
        for (int i = 0; i < 3; i++) {
            float x = cx - 1.5f * chipW - 8 + i * (chipW + 8);
            panel(c, x, 430, chipW, 40, 0xDD0A0F2A, 0xFF4A55A0);
            text(c, chips[i], x + chipW / 2f, 457, 18, ccol[i], Paint.Align.CENTER, true);
        }
        // komponen terpilih dan tombol pasang
        boolean inSel = selected != null && bd.has(selected);
        panel(c, mx0 + 8, 484, mx1 - mx0 - 16, 92, 0xCC0A0F2A, 0xFF4A55A0);
        if (selected != null && selected.cat == tab) {
            fit(c, "part_" + selected.id, mx0 + 16, 490, 80, 80);
            text(c, selected.name, mx0 + 104, 520, 22, 0xFFFFFFFF, Paint.Align.LEFT, true);
            text(c, selected.info(), mx0 + 104, 548, 17, 0xFFB8C0E8, Paint.Align.LEFT, false);
            button(c, mx1 - 8 - 170, 498, 160, 64, inSel ? "LEPAS" : "PASANG", B_ACT, true, inSel ? 0xFFC62828 : 0xFF2B7BFF);
        } else {
            text(c, "Pilih komponen di kanan, lalu tekan PASANG.", (mx0 + mx1) / 2f, 536, 19, 0xFF9AA0B8, Paint.Align.CENTER, false);
        }
        List<String> iss = Model.issues(bd);
        String st = !iss.isEmpty() ? iss.get(0) : (pw ? "Siap" : "Siap dinyalakan");
        text(c, st, (mx0 + mx1) / 2f, 606, 18, !iss.isEmpty() ? 0xFFFF9B6B : 0xFF55FF99, Paint.Align.CENTER, true);
        if (!mineMode && active != null) {
            text(c, "Syarat: skor " + Model.effScore(bd) + "/" + active.minScore + "  RAM " + bd.sum(Model.RAM) + "/" + active.minRam
                    + "  SSD " + bd.sum(Model.SSD) + "/" + active.minSsd, (mx0 + mx1) / 2f, 632, 16, 0xFFFFD84A, Paint.Align.CENTER, true);
        }
    }

    private Build cur() { return mineMode ? mine : build; }

    private boolean isLocked(Part q) {
        return (mineMode ? build : mine).has(q);
    }

    private void req(Canvas c, String s, float x, float y, boolean ok) {
        text(c, ok ? "[v]" : "[ ]", x, y, 20, ok ? 0xFF55FF99 : 0xFFFF6B6B, Paint.Align.LEFT, true);
        text(c, s, x + 44, y, 20, 0xFFDDE4FF, Paint.Align.LEFT, false);
    }

    private ArrayList<Part> invOf(int cat) {
        ArrayList<Part> r = new ArrayList<Part>();
        for (Part q : inv) if (q.cat == cat) r.add(q);
        return r;
    }

    private ArrayList<Part> shopOf(int cat) {
        ArrayList<Part> r = new ArrayList<Part>();
        for (Part q : Model.CATALOG) if (q.cat == cat) r.add(q);
        return r;
    }

    private void drawShop(Canvas c) {
        topBar(c);
        float vw = W + ex;
        // penjaga toko di kiri
        fit(c, "shop_girl", 10, 96, 230, 624);
        // tab kategori: ikon heksagon
        for (int i = 0; i < Model.NCAT; i++) {
            float tx0 = 270 + i * 84, ty0 = 72;
            Btn b = new Btn();
            b.r = new RectF(tx0, ty0, tx0 + 78, ty0 + 78);
            b.id = B_TAB + i;
            b.on = true;
            btns.add(b);
            p.setStyle(Paint.Style.FILL);
            p.setColor(i == tab ? 0x883B9BFF : 0x55000000);
            rf.set(tx0, ty0, tx0 + 78, ty0 + 78);
            c.drawRoundRect(rf, 12, 12, p);
            fit(c, "slot_" + i, tx0 + 3, ty0 + 3, 72, 72);
            if (i == tab) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4f);
                p.setColor(0xFF55C8FF);
                c.drawRoundRect(rf, 12, 12, p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        text(c, "TOKO: " + Model.CAT_NAME[tab], 270 + 8 * 84 + 10, 122, 26, 0xFFFFA24A, Paint.Align.LEFT, true);
        ArrayList<Part> list = shopOf(tab);
        float area = vw - 16 - 270;
        float cw = Math.min(230f, (area - 3 * 22f) / 4f), ch = cw * 1.32f;
        float rowW = list.size() * cw + (list.size() - 1) * 22f;
        float x0 = 270 + (area - rowW) / 2f;
        for (int i = 0; i < list.size() && i < 4; i++) {
            Part q = list.get(i);
            float x = x0 + i * (cw + 22f), y = 166;
            int owned = 0;
            for (Part o : inv) if (o.id == q.id) owned++;
            int pr = price(q);
            int pct = Math.round((pm[q.id] - 1f) * 100f);
            partCard(c, q, x, y, cw, ch, 255, "punya " + owned);
            text(c, q.info(), x + cw / 2f, y + ch + 34, 16, 0xFFFFFFFF, Paint.Align.CENTER, false);
            text(c, "Rp " + fmt(pr), x + cw / 2f, y + ch + 62, 26, pct > 5 ? 0xFFFF9B6B : (pct < -5 ? 0xFF7CFF9B : 0xFFFFFFFF), Paint.Align.CENTER, true);
            text(c, pct > 0 ? "\u25B2 +" + pct + "%" : pct < 0 ? "\u25BC " + pct + "%" : "harga normal", x + cw / 2f, y + ch + 84, 16, pct > 0 ? 0xFFFF9B6B : (pct < 0 ? 0xFF7CFF9B : 0xFFB8C0E8), Paint.Align.CENTER, false);
            button(c, x + 10, y + ch + 94, cw - 20, 44, "BELI", B_BUY + i, money >= pr, 0xFF5BA81E);
        }
        panel(c, 250, 648, 560, 52, 0xEEF2F4FF, 0xFF4A55A0);
        text(c, "Pilih komponen dan tambahkan ke rakitan Anda.", 270, 681, 20, 0xFF1B1F5E, Paint.Align.LEFT, true);
        button(c, vw - 176, 644, 160, 56, "KEMBALI", B_BACK, true, 0xFF4A55A0);
    }

    private void drawResult(Canvas c) {
        topBar(c);
        panel(c, 340, 110, 600, 480, 0xEE161C55, 0xFFB98CFF);
        text(c, result.ok ? "PC TERKIRIM" : "GAGAL", W / 2f, 170, 40, 0xFFFFFFFF, Paint.Align.CENTER, true);
        if (active != null) fit(c, face(active.client, result.ok && result.stars >= 3), 356, 112, 100, 120);
        if (result.ok && result.stars >= 4) {
            for (int k = 0; k < 6; k++) {
                float ph = (time * 0.6f + k / 6f) % 1f;
                float sz = 40 + 50 * (float) Math.sin(ph * Math.PI);
                pic(c, "fx_spark_" + k, 360 + k * 108 - sz / 2f, 130 + (k % 2) * 330 - sz / 2f, sz, sz, (int) (255 * Math.sin(ph * Math.PI)));
            }
        }
        text(c, active == null ? "" : active.client, W / 2f, 212, 26, 0xFFFFD84A, Paint.Align.CENTER, true);
        // bintang
        for (int i = 0; i < 5; i++) {
            float cx = 440 + i * 100, cy = 290;
            starShape(c, cx, cy, 38, i < result.stars ? 0xFFFFD84A : 0xFF3A3F55);
        }
        text(c, "\"" + (complaintMsg != null ? complaintMsg : result.msg) + "\"", W / 2f, 372, 20, complaintMsg != null ? 0xFFFF9B6B : 0xFFDDE4FF, Paint.Align.CENTER, false);
        text(c, "Bayaran: Rp " + fmt(result.payout), W / 2f, 412, 32, 0xFF7CFF9B, Paint.Align.CENTER, true);
        text(c, "EXP +" + result.xp + "    Suhu " + Math.round(result.temp) + "\u00B0C", W / 2f, 444, 22, 0xFF55C8FF, Paint.Align.CENTER, true);
        text(c, "Reputasi " + (lastRepDelta >= 0 ? "+" : "") + lastRepDelta + " (" + reputation + ")" + (lastFine > 0 ? "    Denda Rp " + fmt(lastFine) : ""), W / 2f, 476, 22, lastRepDelta >= 0 ? 0xFF7CFF9B : 0xFFFF6B6B, Paint.Align.CENTER, true);
        if (!brokenNames.isEmpty()) {
            text(c, "Rusak: " + join(brokenNames), W / 2f, 508, 20, 0xFFFF6B6B, Paint.Align.CENTER, true);
        }
        button(c, 520, 530, 240, 52, "OK", B_OK, true, 0xFF1FA85A);
    }

    private static String join(List<String> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(l.get(i));
        }
        return sb.toString();
    }

    private void starShape(Canvas c, float cx, float cy, float r, int col) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? r : r * 0.45f;
            float px = cx + (float) Math.cos(a) * rr, py = cy + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawPath(path, p);
    }

    // ------------------------------------------------------------------ sentuhan

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = (e.getX() - ox) / sc - (fullWidth() ? 0f : ex / 2f), y = (e.getY() - oy) / sc;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = hit(x, y);
                if (screen == S_CLEAN && pressed == null) scrub(x, y);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (screen == S_CLEAN) scrub(x, y);
                return true;
            case MotionEvent.ACTION_UP:
                Btn b = hit(x, y);
                if (b != null && pressed != null && b.id == pressed.id && b.on) act(b.id);
                else if (b != null && !b.on && pressed != null && b.id == pressed.id) disabledHint(b.id);
                pressed = null;
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed = null;
                return true;
            default:
                return true;
        }
    }

    private Btn hit(float x, float y) {
        for (int i = btns.size() - 1; i >= 0; i--) {
            Btn b = btns.get(i);
            if (b.r.contains(x, y)) return b;
        }
        return null;
    }

    private void disabledHint(int id) {
        if (id == B_MON) say("Rakit PC Saya dulu (tombol PC SAYA)");
        else if (id == B_SEND) say(active == null ? "Belum ada order" : "Rakitan belum lengkap / bermasalah");
        else if (id == B_BUILD) say("Terima order dulu");
        else if (id >= B_BUY && id < B_BUY + 10) say("Uang tidak cukup");
    }

    private void act(int id) {
        if (id == B_ORDERS) { screen = S_ORDERS; return; }
        if (id == B_SHOP) { screen = S_SHOP; tab = 0; selected = null; return; }
        if (id == B_BUILD) { mineMode = false; screen = S_BUILD; tab = 0; selected = null; buildPick = false; return; }
        if (id == B_MYPC) { mineMode = true; screen = S_BUILD; tab = 0; selected = null; buildPick = false; return; }
        if (id == B_MON) { deskMine = screen == S_HUB ? true : mineMode; screen = S_DESK; return; }
        if (id == B_MPWR) {
            if (deskMine) mineMon = !mineMon; else orderMon = !orderMon;
            return;
        }
        if (id == B_PWR) { togglePower(screen == S_DESK ? deskMine : mineMode); return; }
        if (id == B_APPS) { screen = S_APPS; return; }
        if (id == B_BACK2) { screen = S_DESK; return; }
        if (id == B_BACK3) { screen = S_BUILD; mineMode = deskMine; return; }
        if (id >= B_OS && id < B_OS + 3) {
            int i = id - B_OS;
            Build db = deskMine ? mine : build;
            int rmv = db.sum(Model.RAM), sdv = db.sum(Model.SSD);
            int cost = deskMine ? OS_PRICE[i] : 0;
            if (osBusy < 0 && money >= cost && rmv > 0 && sdv > 0 && rmv >= OS_RAM[i] && sdv >= OS_SSD[i]) {
                money -= cost;
                osBusy = i;
                osBusyMine = deskMine;
                osT = 0f;
                save();
            } else {
                say("Spesifikasi atau uang kurang");
            }
            return;
        }
        if (id >= B_ICON && id < B_ICON + 3) {
            int i = id - B_ICON;
            if (!deskMine) return;
            if ((appsOwned & (1 << i)) != 0) screen = S_APPS;
            else if (money >= APP_PRICE[i]) {
                money -= APP_PRICE[i];
                appsOwned |= 1 << i;
                save();
                say("Terpasang: " + APP_NAME[i]);
            } else say("Uang tidak cukup");
            return;
        }
        if (id >= B_APPBUY && id < B_APPBUY + 3) {
            int i = id - B_APPBUY;
            if (money >= APP_PRICE[i] && (appsOwned & (1 << i)) == 0) {
                money -= APP_PRICE[i];
                appsOwned |= 1 << i;
                save();
                say("Terpasang: " + APP_NAME[i]);
            }
            return;
        }
        if (id >= B_APPA && id < B_APPA + 8) { appAction(id - B_APPA); return; }
        if (id == B_CLEAN) { screen = S_CLEAN; cleanPart = null; return; }
        if (id == B_BACK) {
            if (screen == S_BUILD && buildPick) { buildPick = false; selected = null; return; }
            screen = S_HUB; cleanPart = null; return;
        }
        if (id == B_BACK4) { buildPick = false; selected = null; return; }
        if (id >= B_OSEL && id < B_OSEL + 3) { ordSel = id - B_OSEL; return; }
        if (id == B_REJECT) {
            Order o = Model.makeOrder(rnd, level);
            ArrayList<Integer> okos = new ArrayList<Integer>();
            for (int k = 0; k < 3; k++) if (OS_RAM[k] <= o.minRam && OS_SSD[k] <= o.minSsd) okos.add(k);
            o.os = okos.get(rnd.nextInt(okos.size()));
            offers[ordSel] = o;
            say("Order ditolak");
            return;
        }
        if (id == B_DONE) { finishClean(); return; }
        if (id >= B_CPART && id < B_CPART + 8) {
            ArrayList<Part> l = new ArrayList<Part>();
            for (Part q : inv) if (q.dust > 0) l.add(q);
            int i = id - B_CPART;
            if (i < l.size()) startClean(l.get(i));
            return;
        }
        if (id >= B_TAB && id < B_TAB + Model.NCAT) { tab = id - B_TAB; selected = null; if (screen == S_BUILD) buildPick = true; return; }
        if (id >= B_ROW && id < B_ROW + 10) {
            ArrayList<Part> l = invOf(tab);
            int i = id - B_ROW;
            if (i < l.size()) {
                if (isLocked(l.get(i))) say("Sedang dipakai di " + (mineMode ? "order" : "PC Saya"));
                else selected = l.get(i);
            }
            return;
        }
        if (id == B_ACT) {
            if (selected == null) return;
            Build cb = cur();
            if (cb.has(selected)) {
                cb.remove(selected);
            } else {
                String er = Model.install(cb, selected);
                if (er != null) say(er);
            }
            if (mineMode) save();
            return;
        }
        if (id >= B_ACCEPT && id < B_ACCEPT + 3) {
            if (active == null) {
                active = offers[id - B_ACCEPT];
                build = new Build();
                orderOs = -1;
                orderPower = false;
                bootOrder = -1f;
                if (osBusy >= 0 && !osBusyMine) osBusy = -1;
                screen = S_HUB;
                say("Order diterima dari " + active.client);
            }
            return;
        }
        if (id >= B_BUY && id < B_BUY + 10) {
            ArrayList<Part> l = shopOf(tab);
            int i = id - B_BUY;
            if (i < l.size() && money >= price(l.get(i))) {
                money -= price(l.get(i));
                inv.add(l.get(i).copy());
                save();
                say("Dibeli: " + l.get(i).name);
            }
            return;
        }
        if (id == B_SEND) {
            sendPc();
            return;
        }
        if (id == B_OK) {
            screen = S_HUB;
            active = null;
            build = new Build();
            orderOs = -1;
            orderPower = false;
            bootOrder = -1f;
            if (osBusy >= 0 && !osBusyMine) osBusy = -1;
            selected = null;
            refreshOffers();
        }
    }

    private void sendPc() {
        if (active == null) return;
        if (!orderPower) { say("Nyalakan PC klien dulu"); return; }
        if (orderOs != active.os) { say("Pasang " + OS_NAME[active.os] + " lewat MONITOR"); return; }
        result = Model.evaluate(build, active);
        if (!result.ok) return;
        testT = 0f;
        testDone = false;
        screen = S_TEST;
    }

    private void finishTest() {
        testDone = true;
        result.payout = Math.round(result.payout * Model.repMult(reputation));
        lastFine = Math.min(money + result.payout, Model.fine(active, result));
        complaintMsg = lastFine > 0 || result.stars <= 2 ? Model.complaint(rnd) : null;
        lastRepDelta = Model.repDelta(result.stars);
        reputation = Math.max(0, Math.min(100, reputation + lastRepDelta));
        money += result.payout - lastFine;
        xp += result.xp;
        while (xp >= level * 100) {
            xp -= level * 100;
            level++;
        }
        brokenNames.clear();
        List<Part> br = Model.applyWear(build, rnd);
        for (Part q : br) {
            brokenNames.add(q.name);
            inv.remove(q);
        }
        save();
        screen = S_RESULT;
    }

    // --------------------------------------------------------- uji coba & bersih

    private void drawTest(Canvas c) {
        float u = Math.min(1f, testT / 4.0f);
        float peak = Math.min(125f, result.temp);
        float cur = 30f + (peak - 30f) * (1f - (1f - u) * (1f - u));
        boolean gaming = active != null && active.needGpu;
        panel(c, 230, 90, 820, 470, 0xFF0A0D26, result.crash && testT > 3f ? 0xFFFF6B6B : 0xFF33E0FF);
        text(c, gaming ? "Menjalankan: Neon Racer (uji beban)" : "Menjalankan: Uji Beban Kantor", 270, 140, 28, 0xFFFFFFFF, Paint.Align.LEFT, true);
        rf.set(270, 170, 270 + 520, 196);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF2A3070);
        c.drawRoundRect(rf, 10, 10, p);
        rf.set(270, 170, 270 + 520 * u, 196);
        p.setColor(0xFF55C8FF);
        c.drawRoundRect(rf, 10, 10, p);
        // layar "game"
        panel(c, 270, 220, 520, 300, 0xFF11163C, 0xFF4A55A0);
        for (int i = 0; i < 6; i++) {
            float yy = 250 + i * 40 + (time * 120f) % 40f;
            if (yy > 505) continue;
            p.setColor(0x6633E0FF);
            c.drawRect(290, yy, 770, yy + 4, p);
        }
        if (result.throttle && !result.crash && testT > 2f) {
            text(c, "THROTTLE: performa turun", 530, 380, 24, 0xFFFFB04A, Paint.Align.CENTER, true);
        }
        // pengukur suhu
        text(c, "SUHU", 920, 140, 24, 0xFFB98CFF, Paint.Align.CENTER, true);
        rf.set(890, 170, 950, 520);
        p.setColor(0xFF2A3070);
        c.drawRoundRect(rf, 14, 14, p);
        float fr = Math.max(0f, Math.min(1f, (cur - 30f) / 95f));
        rf.set(890, 520 - 350 * fr, 950, 520);
        p.setColor(cur >= 100 ? 0xFFFF4B4B : (cur >= 85 ? 0xFFFFB04A : 0xFF55FF99));
        c.drawRoundRect(rf, 14, 14, p);
        text(c, Math.round(cur) + "\u00B0C", 920, 556, 30, 0xFFFFFFFF, Paint.Align.CENTER, true);
        if (result.crash && testT > 3f) {
            panel(c, 330, 300, 400, 130, 0xFFF2F2F2, 0xFFFF4B4B);
            text(c, "Terjadi kesalahan kritis", 530, 345, 26, 0xFF222222, Paint.Align.CENTER, true);
            text(c, "Sistem terlalu panas dan mati.", 530, 385, 20, 0xFF444444, Paint.Align.CENTER, false);
        }
    }

    private void startClean(Part q) {
        cleanPart = q;
        cleanStart = q.dust;
        int n = Math.max(1, q.dust / 6);
        bx = new float[n];
        by = new float[n];
        br = new float[n];
        bgone = new boolean[n];
        for (int i = 0; i < n; i++) {
            bx[i] = 360 + rnd.nextFloat() * 560;
            by[i] = 210 + rnd.nextFloat() * 290;
            br[i] = 22 + rnd.nextFloat() * 20;
        }
        blobTotal = n;
    }

    private int blobsLeft() {
        int k = 0;
        for (boolean g : bgone) if (!g) k++;
        return k;
    }

    private void finishClean() {
        if (cleanPart != null) {
            cleanPart.dust = Math.round(cleanStart * (blobsLeft() / (float) blobTotal));
            save();
        }
        cleanPart = null;
    }

    private void scrub(float x, float y) {
        if (cleanPart == null) return;
        for (int i = 0; i < bx.length; i++) {
            if (!bgone[i]) {
                float dx = bx[i] - x, dy = by[i] - y;
                if (dx * dx + dy * dy < (br[i] + 34) * (br[i] + 34)) bgone[i] = true;
            }
        }
        if (blobsLeft() == 0) {
            say(cleanPart.name + " bersih!");
            finishClean();
        }
    }

    private void drawClean(Canvas c) {
        topBar(c);
        if (cleanPart == null) {
            text(c, "BERSIHKAN KOMPONEN", W / 2f, 100, 38, 0xFFFFFFFF, Paint.Align.CENTER, true);
            ArrayList<Part> l = new ArrayList<Part>();
            for (Part q : inv) if (q.dust > 0) l.add(q);
            for (int i = 0; i < l.size() && i < 7; i++) {
                Part q = l.get(i);
                float y = 130 + i * 70;
                Btn b = new Btn();
                b.r = new RectF(240, y, 1040, y + 62);
                b.id = B_CPART + i;
                b.on = true;
                btns.add(b);
                panel(c, 240, y, 800, 62, 0xCC161C55, 0xFF6C78D8);
                text(c, q.name + "  (" + Model.CAT_NAME[q.cat] + ")", 260, y + 38, 24, 0xFFFFFFFF, Paint.Align.LEFT, true);
                rf.set(700, y + 20, 900, y + 40);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF2A3070);
                c.drawRoundRect(rf, 8, 8, p);
                rf.set(700, y + 20, 700 + 2f * q.dust, y + 40);
                p.setColor(q.dust > 60 ? 0xFFFF6B6B : 0xFFFFB04A);
                c.drawRoundRect(rf, 8, 8, p);
                text(c, q.dust + "%", 1020, y + 40, 22, 0xFFFFFFFF, Paint.Align.RIGHT, true);
            }
            if (l.isEmpty()) text(c, "Semua komponen sudah bersih.", W / 2f, 300, 28, 0xFF9AA0B8, Paint.Align.CENTER, false);
            button(c, 20, 640, 160, 56, "KEMBALI", B_BACK, true, 0xFF4A55A0);
        } else {
            int left = blobsLeft();
            int dustNow = Math.round(cleanStart * (left / (float) blobTotal));
            panel(c, 300, 130, 680, 400, 0xFF1A1F55, 0xFF6C78D8);
            text(c, cleanPart.name, W / 2f, 120, 30, 0xFFFFFFFF, Paint.Align.CENTER, true);
            text(c, "Debu: " + dustNow + "%  - gosok dengan jari", W / 2f, 570, 26, 0xFFFFD84A, Paint.Align.CENTER, true);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < bx.length; i++) {
                if (bgone[i]) continue;
                p.setColor(0xFF8A6A4A);
                c.drawCircle(bx[i], by[i], br[i], p);
                p.setColor(0xFFA88660);
                c.drawCircle(bx[i] - 6, by[i] - 6, br[i] * 0.6f, p);
            }
            button(c, 500, 600, 280, 60, "SELESAI", B_DONE, true, 0xFF1FA85A);
        }
    }

    private void appAction(int k) {
        if (!pcOn()) { say("PC Saya belum menyala"); return; }
        if (k == 0) {
            if (money >= 500) { money -= 500; units += 500f / market; save(); }
            else say("Uang tidak cukup");
        } else if (k == 1) {
            money += Math.round(units * market);
            units = 0f;
            save();
        } else if (k == 2) {
            int g = (int) mineAcc;
            money += g;
            mineAcc -= g;
            save();
            say("Diambil Rp " + fmt(g));
        } else if (k >= 3 && k < 6 && jobIdx < 0) {
            int j = k - 3;
            if (Model.effScore(mine) >= JOB_SCORE[j] && mine.sum(Model.RAM) >= JOB_RAM[j]) {
                jobIdx = j;
                jobT = 0f;
            } else {
                say("Spesifikasi PC Saya kurang");
            }
        }
    }

    private void drawApps(Canvas c) {
        topBar(c);
        boolean on = pcOn();
        text(c, "APLIKASI PC SAYA", 700, 44, 26, 0xFFFF7BC0, Paint.Align.LEFT, true);
        for (int i = 0; i < 3; i++) {
            float x = 40 + i * 410, y = 90, w = 380, h = 520;
            panel(c, x, y, w, h, 0xDD161C55, 0xFF6C78D8);
            text(c, APP_NAME[i], x + 20, y + 44, 28, 0xFFFFD84A, Paint.Align.LEFT, true);
            if ((appsOwned & (1 << i)) == 0) {
                String d = i == 0 ? "Investasikan uangmu. Harga naik turun, ada risiko rugi." : i == 1 ? "Menghasilkan uang pasif dari performa PC Saya." : "Kerjakan proyek online sesuai spesifikasi PC.";
                text(c, d, x + 20, y + 100, 18, 0xFFDDE4FF, Paint.Align.LEFT, false);
                text(c, "Rp " + fmt(APP_PRICE[i]), x + 20, y + 200, 30, 0xFF7CFF9B, Paint.Align.LEFT, true);
                button(c, x + 20, y + 440, 340, 56, "BELI", B_APPBUY + i, money >= APP_PRICE[i], 0xFFE0782C);
                continue;
            }
            if (!on) { text(c, "PC Saya belum menyala", x + 20, y + 100, 22, 0xFFFF9B6B, Paint.Align.LEFT, true); continue; }
            if (i == 0) {
                // grafik
                float mn = 1e9f, mx = 0f;
                for (float v : hist) { mn = Math.min(mn, v); mx = Math.max(mx, v); }
                if (mx - mn < 5f) mx = mn + 5f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3f);
                p.setColor(0xFF55C8FF);
                path.reset();
                for (int k = 0; k < hist.length; k++) {
                    float px = x + 20 + k * (340f / (hist.length - 1));
                    float py = y + 260 - (hist[k] - mn) / (mx - mn) * 130f;
                    if (k == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                c.drawPath(path, p);
                p.setStyle(Paint.Style.FILL);
                text(c, "Harga pasar: " + Math.round(market), x + 20, y + 100, 24, 0xFFFFFFFF, Paint.Align.LEFT, true);
                float val = units * market;
                text(c, "Investasi: Rp " + fmt(Math.round(val)), x + 20, y + 140, 22, 0xFF7CFF9B, Paint.Align.LEFT, true);
                button(c, x + 20, y + 320, 340, 56, "INVESTASI Rp 500", B_APPA, money >= 500, 0xFF2B7BFF);
                button(c, x + 20, y + 390, 340, 56, "JUAL SEMUA", B_APPA + 1, units > 0f, 0xFFE0782C);
            } else if (i == 1) {
                text(c, "Laju: " + Math.round(miningRate()) + " /menit", x + 20, y + 100, 24, 0xFFFFFFFF, Paint.Align.LEFT, true);
                float t = Model.temp(mine);
                text(c, "Suhu: " + Math.round(t) + "\u00B0C", x + 20, y + 140, 22, t >= 85 ? 0xFFFFB04A : 0xFF55FF99, Paint.Align.LEFT, true);
                text(c, "Terkumpul", x + 20, y + 200, 20, 0xFF9AA0B8, Paint.Align.LEFT, false);
                text(c, "Rp " + fmt((int) mineAcc), x + 20, y + 250, 36, 0xFF7CFF9B, Paint.Align.LEFT, true);
                text(c, "Tetap jalan saat game ditutup (maks 2 jam).", x + 20, y + 300, 16, 0xFF9AA0B8, Paint.Align.LEFT, false);
                button(c, x + 20, y + 440, 340, 56, "AMBIL", B_APPA + 2, (int) mineAcc > 0, 0xFF1FA85A);
            } else {
                for (int j = 0; j < 3; j++) {
                    float yy = y + 80 + j * 110;
                    boolean ok = Model.effScore(mine) >= JOB_SCORE[j] && mine.sum(Model.RAM) >= JOB_RAM[j];
                    text(c, JOB_NAME[j] + "  +Rp " + fmt(JOB_PAY[j]), x + 20, yy + 22, 20, ok ? 0xFFFFFFFF : 0xFF888888, Paint.Align.LEFT, true);
                    text(c, "Skor " + JOB_SCORE[j] + ", RAM " + JOB_RAM[j] + "GB, " + (int) JOB_T[j] + " dtk", x + 20, yy + 46, 16, 0xFF9AA0B8, Paint.Align.LEFT, false);
                    if (jobIdx == j) {
                        rf.set(x + 20, yy + 58, x + 360, yy + 78);
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(0xFF2A3070);
                        c.drawRoundRect(rf, 8, 8, p);
                        rf.set(x + 20, yy + 58, x + 20 + 340f * jobT / JOB_T[j], yy + 78);
                        p.setColor(0xFF55FF99);
                        c.drawRoundRect(rf, 8, 8, p);
                    } else {
                        button(c, x + 20, yy + 54, 340, 40, "MULAI", B_APPA + 3 + j, ok && jobIdx < 0, 0xFF2B7BFF);
                    }
                }
            }
        }
        button(c, 20, 640, 160, 56, "KEMBALI", B_BACK2, true, 0xFF4A55A0);
    }

    private void togglePower(boolean m) {
        boolean pw = m ? minePower : orderPower;
        float bt = m ? bootMine : bootOrder;
        Build tb = m ? mine : build;
        if (pw || bt >= 0f) {
            if (m) { minePower = false; bootMine = -1f; } else { orderPower = false; bootOrder = -1f; }
            if (osBusy >= 0 && osBusyMine == m) osBusy = -1;
            save();
            return;
        }
        if (!Model.issues(tb).isEmpty()) { say(Model.issues(tb).get(0)); return; }
        if (m) bootMine = 0f; else bootOrder = 0f;
    }

    private void drawDesk(Canvas c) {
        topBar(c);
        boolean m = deskMine;
        Build db = m ? mine : build;
        boolean pw = m ? minePower : orderPower;
        float bt = m ? bootMine : bootOrder;
        int os = m ? osIdx : orderOs;
        text(c, m ? "MONITOR PC SAYA" : "MONITOR PC KLIEN", 700, 44, 26, m ? 0xFFFF7BC0 : 0xFFB98CFF, Paint.Align.LEFT, true);
        panel(c, 120, 70, 1040, 560, 0xFF0B0E26, 0xFF33E0FF);
        float sx = 150, sy = 100, sw = 980, sh = 440;
        boolean mon = m ? mineMon : orderMon;
        if (!mon) {
            p.setColor(0xFF000000);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "Monitor mati - tekan tombol daya monitor (kanan bawah)", 640, 320, 22, 0xFF445070, Paint.Align.CENTER, false);
        } else if (bt >= 0f) {
            p.setColor(0xFF000000);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "BOOT", 640, 280, 44, 0xFFFFFFFF, Paint.Align.CENTER, true);
            rf.set(540, 320, 740, 336);
            p.setColor(0xFF2A3070);
            c.drawRoundRect(rf, 8, 8, p);
            rf.set(540, 320, 540 + 200 * Math.min(1f, bt / 2f), 336);
            p.setColor(0xFF55C8FF);
            c.drawRoundRect(rf, 8, 8, p);
        } else if (!pw) {
            p.setColor(0xFF000000);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "NO SIGNAL", 640, 310, 34, 0xFF8892B0, Paint.Align.CENTER, true);
            text(c, "PC mati. Nyalakan lewat tombol daya di tower PC.", 640, 350, 20, 0xFF667090, Paint.Align.CENTER, false);
        } else if (osBusy >= 0 && osBusyMine == m) {
            p.setColor(0xFF10204F);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "Memasang " + OS_NAME[osBusy] + "...", 640, 250, 32, 0xFFFFFFFF, Paint.Align.CENTER, true);
            String[] st = {"Menyalin berkas", "Menyiapkan instalasi", "Memasang fitur", "Selesai"};
            text(c, st[Math.min(3, (int) (osT / 0.9f))], 640, 292, 22, 0xFFB8C0E8, Paint.Align.CENTER, false);
            rf.set(440, 320, 840, 346);
            p.setColor(0xFF2A3070);
            c.drawRoundRect(rf, 10, 10, p);
            rf.set(440, 320, 440 + 400 * Math.min(1f, osT / 3.5f), 346);
            p.setColor(0xFF55C8FF);
            c.drawRoundRect(rf, 10, 10, p);
        } else if (os < 0) {
            p.setColor(0xFF10204F);
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            text(c, "PILIH SISTEM OPERASI", 640, 150, 34, 0xFFFFFFFF, Paint.Align.CENTER, true);
            if (!m && active != null) text(c, "Klien meminta: " + OS_NAME[active.os], 640, 178, 20, 0xFFFFD84A, Paint.Align.CENTER, true);
            int rmv = db.sum(Model.RAM), sdv = db.sum(Model.SSD);
            for (int i = 0; i < 3; i++) {
                float x = 190 + i * 300;
                boolean ok = rmv > 0 && sdv > 0 && rmv >= OS_RAM[i] && sdv >= OS_SSD[i];
                int cost = m ? OS_PRICE[i] : 0;
                panel(c, x, 190, 270, 300, 0xFF182464, ok ? 0xFF6C78D8 : 0xFFFF6B6B);
                text(c, OS_NAME[i], x + 135, 240, 28, 0xFFFFFFFF, Paint.Align.CENTER, true);
                text(c, "RAM >= " + OS_RAM[i] + " GB", x + 135, 290, 20, ok ? 0xFFB8C0E8 : 0xFFFF9B9B, Paint.Align.CENTER, false);
                text(c, "SSD >= " + OS_SSD[i] + " GB", x + 135, 318, 20, ok ? 0xFFB8C0E8 : 0xFFFF9B9B, Paint.Align.CENTER, false);
                text(c, m ? "Rp " + fmt(cost) : "Gratis", x + 135, 370, 26, 0xFF7CFF9B, Paint.Align.CENTER, true);
                button(c, x + 25, 410, 220, 54, "PASANG", B_OS + i, ok && money >= cost, 0xFF2B7BFF);
            }
        } else {
            p.setShader(new LinearGradient(sx, sy, sx + sw, sy + sh, 0xFF1B3A9A, 0xFF7A3CFF, Shader.TileMode.CLAMP));
            c.drawRect(sx, sy, sx + sw, sy + sh, p);
            p.setShader(null);
            if (m) {
                for (int i = 0; i < 3; i++) {
                    float x = sx + 30 + i * 150, y = sy + 30;
                    boolean own = (appsOwned & (1 << i)) != 0;
                    Btn b = new Btn();
                    b.r = new RectF(x, y, x + 130, y + 140);
                    b.id = B_ICON + i;
                    b.on = true;
                    btns.add(b);
                    boolean down = pressed != null && pressed.id == b.id;
                    panel(c, x + 15, y, 100, 100, own ? (i == 0 ? 0xFF1FA85A : i == 1 ? 0xFFE0A02C : 0xFF2B7BFF) : 0xFF555A7A, down ? 0xFFFFFFFF : 0xFFCCD4FF);
                    text(c, i == 0 ? "$" : i == 1 ? "#" : "W", x + 65, y + 68, 54, 0xFFFFFFFF, Paint.Align.CENTER, true);
                    text(c, APP_NAME[i], x + 65, y + 124, 16, 0xFFFFFFFF, Paint.Align.CENTER, true);
                    if (!own) text(c, "Rp " + fmt(APP_PRICE[i]), x + 65, y + 142, 15, 0xFFFFD84A, Paint.Align.CENTER, true);
                }
            } else if (active != null) {
                panel(c, 330, 140, 480, 300, 0xEEF4F6FF, 0xFF2B7BFF);
                text(c, "Pesanan " + active.client, 354, 180, 26, 0xFF222222, Paint.Align.LEFT, true);
                text(c, active.title, 354, 210, 20, 0xFF444444, Paint.Align.LEFT, false);
                req2(c, "Skor " + Model.effScore(db) + " / " + active.minScore, 354, 260, Model.metScore(db, active));
                req2(c, "RAM " + db.sum(Model.RAM) + " / " + active.minRam + " GB", 354, 295, Model.metRam(db, active));
                req2(c, "SSD " + db.sum(Model.SSD) + " / " + active.minSsd + " GB", 354, 330, Model.metSsd(db, active));
                req2(c, active.needGpu ? "Kartu grafis" : "Tanpa kartu grafis", 354, 365, Model.metGpu(db, active));
                req2(c, "OS " + OS_NAME[active.os], 354, 400, orderOs == active.os);
            }
            p.setColor(0xCC0B0E26);
            c.drawRect(sx, sy + sh - 44, sx + sw, sy + sh, p);
            text(c, OS_NAME[os], sx + 20, sy + sh - 14, 20, 0xFFFFFFFF, Paint.Align.LEFT, true);
            text(c, Math.round(Model.temp(db)) + "\u00B0C", sx + sw - 20, sy + sh - 14, 20, 0xFF55FF99, Paint.Align.RIGHT, true);
        }
        button(c, 20, 640, 160, 56, "KELUAR", B_BACK3, true, 0xFF4A55A0);
        float mx = 1110, my = 588;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
        p.setColor(mon ? 0xFF55FF99 : 0xFF8892B0);
        c.drawCircle(mx, my, 18, p);
        c.drawLine(mx, my - 12, mx, my - 2, p);
        p.setStyle(Paint.Style.FILL);
        Btn mb = new Btn();
        mb.r = new RectF(mx - 34, my - 34, mx + 34, my + 34);
        mb.id = B_MPWR;
        mb.on = true;
        btns.add(mb);
        text(c, "daya monitor", mx - 30, my + 6, 16, 0xFF8892B0, Paint.Align.RIGHT, false);
    }

    private void req2(Canvas c, String s, float x, float y, boolean ok) {
        text(c, ok ? "[v]" : "[ ]", x, y, 22, ok ? 0xFF1FA85A : 0xFFC0392B, Paint.Align.LEFT, true);
        text(c, s, x + 46, y, 22, 0xFF222222, Paint.Align.LEFT, false);
    }
}
