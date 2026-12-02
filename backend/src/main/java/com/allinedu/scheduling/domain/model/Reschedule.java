package com.allinedu.scheduling.domain.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class Reschedule {

    public enum Outcome {
        SE_CORRE,
        NO_CABE,
        SIN_FECHA
    }

    public record Move(ClassOccurrence from, ClassOccurrence to, Outcome outcome) {
    }

    public record Plan(List<Move> moves) {

        public List<Move> overflow() {
            return moves.stream().filter(m -> m.outcome() == Outcome.NO_CABE).toList();
        }
    }

    private Reschedule() {
    }

    public static Plan propose(List<ClassOccurrence> classes, Predicate<ClassOccurrence> blocked,
                               Long unitId, Set<Long> leaveOut) {
        Set<Long> areas = new LinkedHashSet<>();
        classes.stream().filter(blocked).forEach(c -> areas.add(c.areaId()));

        List<Move> moves = new ArrayList<>();
        for (Long area : areas) {
            List<ClassOccurrence> ofArea = classes.stream()
                    .filter(c -> c.areaId().equals(area))
                    .sorted()
                    .toList();
            ClassOccurrence firstBlocked = ofArea.stream().filter(blocked).findFirst().orElseThrow();
            List<ClassOccurrence> chain = ofArea.stream()
                    .filter(c -> c.compareTo(firstBlocked) >= 0 && c.bookedIn(unitId))
                    .toList();
            List<ClassOccurrence> free = ofArea.stream()
                    .filter(c -> !blocked.test(c) && c.outcome() == null
                            && (c.session() == null || c.bookedIn(unitId)))
                    .toList();

            int cursor = 0;
            for (ClassOccurrence from : chain) {
                if (leaveOut.contains(from.session().id())) {
                    moves.add(new Move(from, null, Outcome.SIN_FECHA));
                    continue;
                }
                while (cursor < free.size() && free.get(cursor).compareTo(from) < 0) {
                    cursor++;
                }
                if (cursor == free.size()) {
                    moves.add(new Move(from, null, Outcome.NO_CABE));
                    continue;
                }
                ClassOccurrence to = free.get(cursor++);
                if (!to.sameClassAs(from)) {
                    moves.add(new Move(from, to, Outcome.SE_CORRE));
                }
            }
        }
        moves.sort(Comparator.comparing(Move::from));
        return new Plan(List.copyOf(moves));
    }
}
