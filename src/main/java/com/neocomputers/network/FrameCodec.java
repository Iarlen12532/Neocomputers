package com.neocomputers.network;

import com.neocomputers.vm.ScreenBuffer;
import java.io.ByteArrayOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class FrameCodec {
    /** Pacote de servidor para cliente aceita ate 1 MiB; deixa folga. */
    public static final int MAX_PACKET = 1_000_000;

    public static byte[] compress(ScreenBuffer.Snapshot s) {
        Deflater d = new Deflater(Deflater.BEST_SPEED);
        d.setInput(s.rgb());
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(256, s.rgb().length / 8));
        byte[] buf = new byte[8192];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return out.toByteArray();
    }

    /** Retorna null se invalido. */
    public static byte[] decompress(byte[] z, int w, int h) {
        if (w < 1 || h < 1 || w > 1024 || h > 1024) return null;
        byte[] raw = new byte[w * h * 3];
        Inflater inf = new Inflater();
        try {
            inf.setInput(z);
            int n = 0;
            while (n < raw.length && !inf.finished()) {
                int r = inf.inflate(raw, n, raw.length - n);
                if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                n += r;
            }
            return n == raw.length ? raw : null;
        } catch (DataFormatException e) {
            return null;
        } finally {
            inf.end();
        }
    }

    private FrameCodec() {}
}
