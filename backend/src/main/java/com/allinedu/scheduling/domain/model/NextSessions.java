package com.allinedu.scheduling.domain.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class NextSessions {

    public record ClassKey(Long slotId, LocalDate date) {
    }

    private NextSessions() {
    }

    public static Map<ClassKey, CourseSession> assign(List<ClassOccurrence> classes, LocalDate from,
                                                      Function<Long, CoursePlan> planOfArea) {
        Map<Long, Iterator<CourseSession>> queues = new HashMap<>();
        Map<ClassKey, CourseSession> next = new HashMap<>();
        for (ClassOccurrence c : classes.stream().sorted().toList()) {
            if (c.session() != null || c.outcome() != null || c.date().isBefore(from)) {
                continue;
            }
            Iterator<CourseSession> queue = queues.computeIfAbsent(c.areaId(),
                    area -> queueOf(planOfArea.apply(area)));
            if (queue.hasNext()) {
                next.put(new ClassKey(c.slotId(), c.date()), queue.next());
            }
        }
        return next;
    }

    private static Iterator<CourseSession> queueOf(CoursePlan plan) {
        List<CourseSession> queue = new ArrayList<>(plan.pending());
        for (int n = plan.defined() + 1; n <= plan.total(); n++) {
            queue.add(new CourseSession(null, n, plan.total(), null));
        }
        return queue.iterator();
    }
}
