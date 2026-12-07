package com.pylo.service;

import com.pylo.navigation.NavigationService;
import com.pylo.navigation.Route;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LearnerSearchService {

    public record SearchResult(String category, String title, String detail, String icon, Runnable action) {}

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final LearnerExerciseService exerciseService = LearnerExerciseService.getInstance();
    private final FormationCatalogService formationService = FormationCatalogService.getInstance();
    private final NavigationService navigation = NavigationService.getInstance();

    public List<SearchResult> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.FRENCH);
        if (q.length() < 2) {
            return List.of();
        }

        List<SearchResult> results = new ArrayList<>();

        for (LearnerStation station : stationService.getStations()) {
            String hay = ("station " + station.number() + " " + station.name() + " " + station.description()).toLowerCase(Locale.FRENCH);
            if (hay.contains(q)) {
                results.add(new SearchResult("Stations / Niveaux",
                        "Station " + station.number() + " - " + station.name(),
                        station.description(), station.icon(), () -> {
                    stationService.openStation(station);
                    navigation.navigateTo(Route.STATION_DETAIL);
                }));
            }
            for (LearnerStation.Course course : station.courses()) {
                String ch = (course.title() + " " + course.description()).toLowerCase(Locale.FRENCH);
                if (ch.contains(q)) {
                    results.add(new SearchResult("Cours", course.title(),
                            "Station " + station.number() + " - " + station.name(), "fth-book-open", () -> {
                        stationService.openStation(station);
                        stationService.openCourse(course);
                        navigation.navigateTo(Route.COURSE_DETAIL);
                    }));
                }
            }
        }

        for (LearnerExercise exercise : exerciseService.getExercises()) {
            String eh = (exercise.title() + " " + exercise.prompt() + " " + exercise.courseTitle() + " " + exercise.stationName()).toLowerCase(Locale.FRENCH);
            if (eh.contains(q)) {
                results.add(new SearchResult("Exercices", exercise.title(),
                        exercise.stationLabel() + " / " + exercise.courseTitle(), "fth-code", () -> {
                    LearnerStation station = stationService.getStations().stream()
                            .filter(s -> s.number().equals(exercise.stationNumber())).findFirst().orElse(null);
                    if (station == null) return;
                    LearnerStation.Course course = station.courses().stream()
                            .filter(c -> c.title().equals(exercise.courseTitle())).findFirst().orElse(null);
                    if (course == null) return;
                    stationService.openExercise(station, course, exercise.exerciseIndex());
                    navigation.navigateTo(Route.COURSE_DETAIL);
                }));
            }
        }

        for (Formation formation : formationService.getFormations()) {
            String fh = (formation.title() + " " + formation.description() + " " + formation.skills()).toLowerCase(Locale.FRENCH);
            if (fh.contains(q)) {
                results.add(new SearchResult("Formations", formation.title(),
                        formation.level() + " - " + formation.teacher(), "fth-compass", () -> {
                    navigation.navigateTo(Route.MY_COURSES);
                }));
            }
        }

        // dedupe by category+title
        Map<String, SearchResult> dedup = new LinkedHashMap<>();
        for (SearchResult r : results) {
            dedup.putIfAbsent(r.category() + "|" + r.title(), r);
        }
        return new ArrayList<>(dedup.values()).stream().limit(10).toList();
    }
}
