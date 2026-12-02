package com.allinedu.drafting.infrastructure.adapter.out.async;

import com.allinedu.drafting.domain.port.out.BackgroundTaskPort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** La preparación en lote corre en el executor del telar, fuera del hilo de la petición. */
@Component
class AsyncBackgroundTaskAdapter implements BackgroundTaskPort {

    @Override
    @Async("telarExecutor")
    public void run(Runnable task) {
        task.run();
    }
}
