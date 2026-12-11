package com.neocomputers.vm.components;

import com.neocomputers.core.NCConfig;
import com.neocomputers.vm.Component;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaString;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/**
 * Placa de internet (so HTTP/HTTPS, como "internet card" do OpenComputers). Assincrona: request() devolve um
 * numero; finishConnect() fica true quando a resposta chegou; read() entrega o corpo aos poucos.
 * Redes locais (127.x, 10.x, 192.168.x...) sao bloqueadas por padrao para ninguem atacar o servidor por dentro.
 */
public final class InternetComponent implements Component {
    private static final int MAX_REQUESTS = 6, MAX_REDIRECTS = 5;
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "neocomputers-http");
        t.setDaemon(true);
        return t;
    });
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(8)).build();

    private record Result(int code, String message, Map<String, List<String>> headers, byte[] body, String error) {}

    private static final class Req {
        final CompletableFuture<Result> fut;
        int pos;
        Req(CompletableFuture<Result> f) { this.fut = f; }
    }

    private final String address;
    private final Map<Integer, Req> reqs = new HashMap<>();
    private int next = 1;

    public InternetComponent(String machineAddress) {
        this.address = UUID.nameUUIDFromBytes((machineAddress + ":internet").getBytes(StandardCharsets.UTF_8)).toString();
    }

    @Override public String type() { return "internet"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("isHttpEnabled", "isTcpEnabled", "request", "finishConnect", "response", "read", "close");
    }

    @Override
    public void onStop() {
        for (Req r : reqs.values()) r.fut.cancel(true);
        reqs.clear();
    }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "isHttpEnabled": return LuaValue.valueOf(NCConfig.INTERNET_ENABLED.get());
            case "isTcpEnabled": return LuaValue.FALSE;
            case "request": {
                if (!NCConfig.INTERNET_ENABLED.get()) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("internet disabled"));
                if (reqs.size() >= MAX_REQUESTS) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("too many open requests"));
                String url = a.checkjstring(1);
                String post = a.arg(2).isnil() ? null : a.checkjstring(2);
                Map<String, String> headers = new LinkedHashMap<>();
                if (a.arg(3).istable()) {
                    LuaTable t = a.checktable(3);
                    LuaValue k = LuaValue.NIL;
                    int n = 0;
                    while (n++ < 16) {
                        Varargs nx = t.next(k);
                        if ((k = nx.arg1()).isnil()) break;
                        headers.put(k.tojstring(), nx.arg(2).tojstring());
                    }
                }
                try {
                    URI.create(url);
                } catch (IllegalArgumentException e) {
                    return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("invalid url"));
                }
                int id = next++;
                reqs.put(id, new Req(CompletableFuture.supplyAsync(() -> fetch(url, post, headers), POOL)));
                return LuaValue.valueOf(id);
            }
            case "finishConnect": {
                Req r = req(a);
                if (!r.fut.isDone()) return LuaValue.FALSE;
                Result res = result(r);
                if (res.error() != null) throw new LuaError(res.error());
                return LuaValue.TRUE;
            }
            case "response": {
                Req r = req(a);
                if (!r.fut.isDone()) return LuaValue.NIL;
                Result res = result(r);
                if (res.error() != null) throw new LuaError(res.error());
                LuaTable h = new LuaTable();
                for (Map.Entry<String, List<String>> e : res.headers().entrySet()) {
                    if (e.getKey() == null) continue;
                    LuaTable vals = new LuaTable();
                    for (int i = 0; i < e.getValue().size(); i++) vals.set(i + 1, LuaValue.valueOf(e.getValue().get(i)));
                    h.set(e.getKey(), vals);
                }
                return LuaValue.varargsOf(new LuaValue[] {LuaValue.valueOf(res.code()), LuaValue.valueOf(res.message()), h});
            }
            case "read": {
                Req r = req(a);
                if (!r.fut.isDone()) return LuaValue.valueOf("");          // ainda baixando
                Result res = result(r);
                if (res.error() != null) throw new LuaError(res.error());
                if (r.pos >= res.body().length) return LuaValue.NIL;       // fim
                int n = (int) Math.max(1, Math.min(a.optdouble(2, 8192), 65_536));
                int len = Math.min(n, res.body().length - r.pos);
                LuaString s = LuaString.valueOf(res.body(), r.pos, len);
                r.pos += len;
                return s;
            }
            case "close": {
                Req r = reqs.remove(a.checkint(1));
                if (r != null) r.fut.cancel(true);
                return LuaValue.NONE;
            }
            default: throw new LuaError("no such method: " + m);
        }
    }

    private Req req(Varargs a) {
        Req r = reqs.get(a.checkint(1));
        if (r == null) throw new LuaError("bad request handle");
        return r;
    }

    private static Result result(Req r) {
        try {
            return r.fut.get();
        } catch (Exception e) {
            return new Result(0, "", Map.of(), new byte[0], "request failed");
        }
    }

    // ---------- download (thread do pool) ----------
    private static void check(URI u) throws Exception {
        String sch = u.getScheme();
        if (sch == null || !(sch.equalsIgnoreCase("http") || sch.equalsIgnoreCase("https"))) throw new IllegalArgumentException("only http/https");
        String host = u.getHost();
        if (host == null || host.isEmpty()) throw new IllegalArgumentException("invalid host");
        if (NCConfig.INTERNET_ALLOW_LOCAL.get()) return;
        for (InetAddress ia : InetAddress.getAllByName(host)) {
            byte[] b = ia.getAddress();
            boolean ula = b.length == 16 && (b[0] & 0xFE) == 0xFC;           // fc00::/7
            boolean cgnat = b.length == 4 && (b[0] & 0xFF) == 100 && (b[1] & 0xC0) == 64;   // 100.64.0.0/10
            if (ia.isAnyLocalAddress() || ia.isLoopbackAddress() || ia.isLinkLocalAddress() || ia.isSiteLocalAddress()
                    || ia.isMulticastAddress() || ula || cgnat) {
                throw new IllegalArgumentException("local network blocked");
            }
        }
    }

    private static Result fetch(String url, String post, Map<String, String> headers) {
        try {
            URI uri = URI.create(url);
            int max = NCConfig.INTERNET_MAX_BYTES.get();
            for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                check(uri);
                HttpRequest.Builder b = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(NCConfig.INTERNET_TIMEOUT_SEC.get()))
                        .header("User-Agent", "NeoComputers/7 (Minecraft mod)");
                for (Map.Entry<String, String> h : headers.entrySet()) {
                    try { b.header(h.getKey(), h.getValue()); } catch (IllegalArgumentException ignored) { }
                }
                if (post != null && hop == 0) {
                    if (!headers.containsKey("Content-Type")) b.header("Content-Type", "application/x-www-form-urlencoded");
                    b.POST(HttpRequest.BodyPublishers.ofString(post));
                } else {
                    b.GET();
                }
                HttpResponse<InputStream> resp = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofInputStream());
                int code = resp.statusCode();
                if (code >= 300 && code < 400 && resp.headers().firstValue("Location").isPresent()) {
                    resp.body().close();
                    uri = uri.resolve(resp.headers().firstValue("Location").get());
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try (InputStream in = resp.body()) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > max) return new Result(0, "", Map.of(), new byte[0], "response too large");
                    }
                }
                return new Result(code, code == 200 ? "OK" : "HTTP " + code, resp.headers().map(), out.toByteArray(), null);
            }
            return new Result(0, "", Map.of(), new byte[0], "too many redirects");
        } catch (Exception e) {
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return new Result(0, "", Map.of(), new byte[0], msg.length() > 120 ? msg.substring(0, 120) : msg);
        }
    }
}
