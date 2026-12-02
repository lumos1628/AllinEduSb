package com.allinedu.planning.domain.model;

import java.util.List;

public record CoursePlan(int total, int defined, List<CourseSession> pending) {
}
