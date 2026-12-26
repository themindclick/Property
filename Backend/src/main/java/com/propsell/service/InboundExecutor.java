package com.propsell.service;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Runs inbound message handling in the background so the WhatsApp webhook can answer Meta in milliseconds
 * (Meta retries if you are slow). Set propsell.inbound.async=false to run inline, which tests do.
 */
@Component
public class InboundExecutor {

    private final ExecutorService pool;

    public InboundExecutor(@Value("${propsell.inbound.async:true}") boolean async) {
        this.pool = async ? Executors.newFixedThreadPool(4) : null;
    }

    public void run(Runnable task) {
        if (pool == null) {
            task.run();
        } else {
            pool.execute(task);
        }
    }

    @PreDestroy
    void stop() {
        if (pool != null) {
            pool.shutdown();
        }
    }
}
