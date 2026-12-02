package com.allinedu.drafting.infrastructure.adapter.out.async;

import com.allinedu.drafting.domain.model.DraftJob;
import com.allinedu.drafting.domain.port.out.DraftJobStorePort;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Preparaciones de unidad en curso o recién terminadas. En memoria a propósito:
 * si el servidor se reinicia, las sesiones ya generadas quedan guardadas y el
 * docente vuelve a pulsar.
 */
@Component
class InMemoryDraftJobStore implements DraftJobStorePort {

    private final Map<Long, Progress> jobs = new ConcurrentHashMap<>();

    @Override
    public boolean running(Long unitId) {
        Progress progress = jobs.get(unitId);
        return progress != null && progress.running;
    }

    @Override
    public boolean startIfIdle(Long unitId, int total) {
        synchronized (jobs) {
            Progress current = jobs.get(unitId);
            if (current != null && current.running) {
                return false;
            }
            jobs.put(unitId, new Progress(total));
            return true;
        }
    }

    @Override
    public void markCurrent(Long unitId, Long sessionId) {
        Progress progress = jobs.get(unitId);
        if (progress != null) {
            progress.currentSessionId = sessionId;
        }
    }

    @Override
    public void markDone(Long unitId) {
        Progress progress = jobs.get(unitId);
        if (progress != null) {
            progress.done++;
        }
    }

    @Override
    public void markFailed(Long unitId) {
        Progress progress = jobs.get(unitId);
        if (progress != null) {
            progress.failed++;
        }
    }

    @Override
    public void finish(Long unitId) {
        Progress progress = jobs.get(unitId);
        if (progress != null) {
            progress.currentSessionId = null;
            progress.running = false;
        }
    }

    @Override
    public DraftJob snapshot(Long unitId, int pending) {
        Progress progress = jobs.get(unitId);
        return progress == null ? DraftJob.idle(pending)
                : new DraftJob(progress.running, progress.total, progress.done, progress.failed,
                        progress.currentSessionId, pending);
    }

    /** Un solo hilo escribe; los campos volatile dejan leer el avance al día. */
    private static final class Progress {
        private final int total;
        private volatile int done;
        private volatile int failed;
        private volatile Long currentSessionId;
        private volatile boolean running = true;

        private Progress(int total) {
            this.total = total;
        }
    }
}
