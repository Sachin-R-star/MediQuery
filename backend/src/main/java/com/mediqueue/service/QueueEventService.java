package com.mediqueue.service;

import com.mediqueue.dto.ClinicOverviewDto;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class QueueEventService {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe(ClinicOverviewDto initialSnapshot) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> {
            emitter.complete();
            emitters.remove(emitter);
        });
        emitter.onError(ex -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event().name("queue-update").data(initialSnapshot));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void broadcastQueueUpdate(ClinicOverviewDto overview) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("queue-update").data(overview));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }
}
