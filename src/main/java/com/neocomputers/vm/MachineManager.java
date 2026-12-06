package com.neocomputers.vm;

import com.neocomputers.core.NCConfig;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Pool de threads das VMs Lua: nada de Lua roda na thread do servidor. Data centers aumentam o pool. */
public final class MachineManager {
    private static final int HARD_MAX = 64;
    private static ThreadPoolExecutor pool;

    public static synchronized ThreadPoolExecutor pool() {
        if (pool == null) {
            AtomicInteger n = new AtomicInteger();
            int size = NCConfig.VM_THREADS.get();
            pool = new ThreadPoolExecutor(size, size, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), r -> {
                Thread t = new Thread(r, "NC-VM-" + n.incrementAndGet());
                t.setDaemon(true);
                return t;
            });
        }
        return pool;
    }

    /** Aumenta (nunca diminui) o numero de threads do pool; usado pelos data centers. */
    public static synchronized void ensureThreads(int wanted) {
        int n = Math.max(1, Math.min(HARD_MAX, wanted));
        ThreadPoolExecutor p = pool();
        if (n > p.getMaximumPoolSize()) {
            p.setMaximumPoolSize(n);
            p.setCorePoolSize(n);
        }
    }

    public static synchronized void shutdown() {
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    private MachineManager() {}
}
