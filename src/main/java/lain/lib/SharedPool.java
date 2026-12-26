package lain.lib;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public final class SharedPool {

    // Downloads block for up to their read timeout, so the pool needs enough threads to run them in parallel.
    // With an unbounded queue a ThreadPoolExecutor never grows past its core size, so core and max are set equal.
    private static final int POOL_SIZE = Math.min(Math.max(4, Runtime.getRuntime().availableProcessors() * 4), 64);

    private static final ExecutorService thePool = createPool();

    private static ThreadPoolExecutor createPool() {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                POOL_SIZE,
                POOL_SIZE,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                SharedPool::newWorker);
        pool.allowCoreThreadTimeOut(true); // idle threads are released after 60 seconds
        return pool;
    }

    private SharedPool() {
        throw new Error("NoInstance");
    }

    private static Thread newWorker(Runnable target) {
        Thread thread = new Thread(target, "SharedPoolWorker");
        if (!thread.isDaemon())
            thread.setDaemon(true);
        if (thread.getPriority() != Thread.NORM_PRIORITY)
            thread.setPriority(Thread.NORM_PRIORITY);
        return thread;
    }

    public static void execute(Runnable command) {
        thePool.execute(command);
    }

}
