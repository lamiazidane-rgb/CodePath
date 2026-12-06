package com.pylo.service;

import java.util.List;

public record Formation(
        String id,
        String title,
        String teacher,
        String teacherBio,
        String level,
        String duration,
        int courseCount,
        double rating,
        String description,
        List<String> prerequisites,
        List<String> objectives,
        List<String> skills,
        List<FormationLevel> levels
) {
    public record FormationLevel(String name, String threshold) {}

    public int levelCount() {
        return levels == null ? 0 : levels.size();
    }
}
