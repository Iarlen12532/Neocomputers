package com.neocomputers.vm;

import com.neocomputers.core.NCConfig;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Pool de threads das VMs Lua: nada de Lua roda na thread do servidor. */
public final class MachineManager {
    private static ExecutorService pool;

    public static synchronized ExecutorService pool() {
        if (pool == null) {
            AtomicInteger n = new AtomicInteger();
            pool = Executors.newFixedThreadPool(NCConfig.VM_THREADS.get(), r -> {
                Thread t = new Thread(r, "NC-VM-" + n.incrementAndGet());
                t.setDaemon(true);
                return t;
            });
        }
        return pool;
    }

    public static synchronized void shutdown() {
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    private MachineManager() {}
}
