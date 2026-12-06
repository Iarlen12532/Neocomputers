package com.neocomputers.vm;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Redes de roteadores: maquinas ligadas ao mesmo grupo de roteadores trocam mensagens. Thread-safe. */
public final class RouterNetwork {
    public static final class Endpoint {
        public final LuaMachine machine;
        public final String address;
        public final Set<Integer> ports = ConcurrentHashMap.newKeySet();
        public Endpoint(LuaMachine machine, String address) { this.machine = machine; this.address = address; }
    }

    private static final Map<String, Map<String, Endpoint>> NETS = new ConcurrentHashMap<>();

    public static void join(String net, Endpoint e) {
        NETS.computeIfAbsent(net, k -> new ConcurrentHashMap<>()).put(e.address, e);
    }

    public static void leave(String net, String address) {
        Map<String, Endpoint> m = NETS.get(net);
        if (m == null) return;
        m.remove(address);
        if (m.isEmpty()) NETS.remove(net, m);
    }

    /** target == null: broadcast. Retorna quantas maquinas receberam. */
    public static int deliver(String net, Endpoint from, String target, int port, Object[] payload) {
        Map<String, Endpoint> m = NETS.get(net);
        if (m == null) return 0;
        int n = 0;
        for (Endpoint e : m.values()) {
            if (e == from || !e.ports.contains(port)) continue;
            if (target != null && !target.equals(e.address)) continue;
            Object[] sig = new Object[4 + payload.length];
            sig[0] = "modem_message"; sig[1] = e.address; sig[2] = from.address; sig[3] = port;
            System.arraycopy(payload, 0, sig, 4, payload.length);
            e.machine.pushSignal(sig);
            n++;
        }
        return n;
    }

    private RouterNetwork() {}
}
