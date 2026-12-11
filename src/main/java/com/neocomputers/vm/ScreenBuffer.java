package com.neocomputers.vm;

import com.neocomputers.core.NCConfig;
import java.text.Normalizer;
import java.util.Arrays;

/** Framebuffer 24-bit (RRGGBB). Coordenadas 1-based, como no OpenComputers. Thread-safe. */
public final class ScreenBuffer {
    public record Snapshot(int w, int h, byte[] rgb) {}

    private int w, h;
    private int[] px;
    private boolean dirty = true;
    private int limW = 960, limH = 400;

    public ScreenBuffer(int w, int h) { alloc(w, h); }

    private void alloc(int nw, int nh) { w = nw; h = nh; px = new int[nw * nh]; dirty = true; }

    public synchronized int width() { return w; }
    public synchronized int height() { return h; }
    public synchronized boolean isDirty() { return dirty; }
    public synchronized void clearDirty() { dirty = false; }

    public synchronized int maxWidth() { return Math.min(limW, NCConfig.SCREEN_MAX_WIDTH.get()); }
    public synchronized int maxHeight() { return Math.min(limH, NCConfig.SCREEN_MAX_HEIGHT.get()); }

    /** Define o limite da placa de video e volta para a resolucao padrao (limitada). */
    public synchronized void configure(int maxW, int maxH) {
        limW = maxW; limH = maxH;
        // a resolucao inicial acompanha a placa de video: GPU melhor = mais pixels = texto menor
        alloc(maxWidth(), maxHeight());
    }

    public synchronized boolean resize(int nw, int nh) {
        if (nw < 16 || nh < 16 || nw > maxWidth() || nh > maxHeight()) return false;
        if ((long) nw * nh * 3 > 900_000L) return false;
        alloc(nw, nh);
        return true;
    }

    public synchronized void set(int x, int y, int c) {
        if (x < 1 || y < 1 || x > w || y > h) return;
        px[(y - 1) * w + (x - 1)] = c & 0xFFFFFF;
        dirty = true;
    }

    public synchronized int get(int x, int y) {
        if (x < 1 || y < 1 || x > w || y > h) return 0;
        return px[(y - 1) * w + (x - 1)];
    }

    public synchronized void fill(int x, int y, int fw, int fh, int c) {
        int x0 = Math.max(1, x), y0 = Math.max(1, y);
        int x1 = Math.min(w, x + fw - 1), y1 = Math.min(h, y + fh - 1);
        c &= 0xFFFFFF;
        for (int yy = y0; yy <= y1; yy++) {
            int base = (yy - 1) * w;
            for (int xx = x0; xx <= x1; xx++) px[base + xx - 1] = c;
        }
        dirty = true;
    }

    public synchronized void clear(int c) { Arrays.fill(px, c & 0xFFFFFF); dirty = true; }

    public synchronized void rect(int x, int y, int rw, int rh, int c) {
        if (rw < 1 || rh < 1) return;
        fill(x, y, rw, 1, c); fill(x, y + rh - 1, rw, 1, c);
        fill(x, y, 1, rh, c); fill(x + rw - 1, y, 1, rh, c);
    }

    public synchronized void line(int x0, int y0, int x1, int y1, int c) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        for (int i = 0; i < w + h + 4; i++) {
            set(x0, y0, c);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    /** Texto com fonte 6x8. bg < 0 = fundo transparente. */
    public synchronized void text(int x, int y, String s, int fg, int bg) {
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        fg &= 0xFFFFFF;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            int ox = x + i * Font5x7.W;
            if (ox > w) break;
            if (bg >= 0) fill(ox, y, Font5x7.W, Font5x7.H, bg);
            for (int col = 0; col < 5; col++) {
                int bits = Font5x7.column(ch, col);
                for (int row = 0; row < 8; row++) {
                    if (((bits >> row) & 1) != 0) set(ox + col, y + row, fg);
                }
            }
        }
    }

    /** Dados RGB brutos (3 bytes/pixel). transparent < 0 = sem cor transparente. */
    public synchronized void blit(int x, int y, int bw, int bh, byte[] data, int transparent) {
        if (bw < 1 || bh < 1 || (long) bw * bh * 3 > data.length) return;
        for (int j = 0; j < bh; j++) {
            for (int i = 0; i < bw; i++) {
                int o = (j * bw + i) * 3;
                int c = ((data[o] & 0xFF) << 16) | ((data[o + 1] & 0xFF) << 8) | (data[o + 2] & 0xFF);
                if (c == transparent) continue;
                set(x + i, y + j, c);
            }
        }
    }

    public synchronized void copy(int x, int y, int cw, int ch, int dx, int dy) {
        int[] tmp = new int[Math.max(0, cw) * Math.max(0, ch)];
        for (int j = 0; j < ch; j++) for (int i = 0; i < cw; i++) tmp[j * cw + i] = get(x + i, y + j);
        for (int j = 0; j < ch; j++) for (int i = 0; i < cw; i++) set(x + i + dx, y + j + dy, tmp[j * cw + i]);
    }

    public synchronized Snapshot snapshot() {
        byte[] out = new byte[w * h * 3];
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            out[i * 3] = (byte) (c >> 16);
            out[i * 3 + 1] = (byte) (c >> 8);
            out[i * 3 + 2] = (byte) c;
        }
        return new Snapshot(w, h, out);
    }
}
