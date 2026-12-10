package com.pylo.navigation;

import com.pylo.view.pages.admin.*;
import com.pylo.view.pages.learner.LearnerAssessmentResultPage;
import com.pylo.view.pages.learner.LearnerAssessmentTestPage;
import com.pylo.view.pages.learner.LearnerCoursePage;
import com.pylo.view.pages.learner.LearnerDashboardPage;
import com.pylo.view.pages.learner.LearnerExercisesPage;
import com.pylo.view.pages.learner.LearnerFormationsPage;
import com.pylo.view.pages.learner.LearnerFoundObjectsPage;
import com.pylo.view.pages.learner.LearnerLevelsPage;
import com.pylo.view.pages.learner.LearnerResultsPage;
import com.pylo.view.pages.learner.LearnerStationPage;
import com.pylo.view.pages.teacher.cours.CoursView;
import com.pylo.view.pages.teacher.dashboard.DashboardView;
import com.pylo.view.pages.teacher.exercice.ExerciceView;
import com.pylo.view.pages.teacher.niveau.NiveauView;
import com.pylo.view.pages.teacher.test.TestView;

import javafx.scene.Node;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registre des pages : associe (rôle, route) à une fabrique de page.
 * Route non enregistrée = page temporaire (PlaceholderPage).
 */
public final class PageRegistry {

    private static final Map<Role, Map<Route, Supplier<? extends Node>>> PAGES = new EnumMap<>(Role.class);

    static {
        for (Role role : Role.values()) {
            PAGES.put(role, new EnumMap<>(Route.class));
        }

        // ======== APPRENANT ========
        register(Role.LEARNER, Route.DASHBOARD, LearnerDashboardPage::new);
        register(Role.LEARNER, Route.MY_LEVELS, LearnerLevelsPage::new);
        register(Role.LEARNER, Route.MY_COURSES, LearnerFormationsPage::new);
        register(Role.LEARNER, Route.MY_EXERCISES, LearnerExercisesPage::new);
        register(Role.LEARNER, Route.STATION_DETAIL, LearnerStationPage::new);
        register(Role.LEARNER, Route.COURSE_DETAIL, LearnerCoursePage::new);
        register(Role.LEARNER, Route.ASSESSMENT_TEST, LearnerAssessmentTestPage::new);
        register(Role.LEARNER, Route.ASSESSMENT_RESULT, LearnerAssessmentResultPage::new);
        register(Role.LEARNER, Route.MY_BADGES, LearnerFoundObjectsPage::new);
        register(Role.LEARNER, Route.MY_PROGRESSION, LearnerResultsPage::new);

        // ======== ENSEIGNANT ========
        register(Role.TEACHER, Route.DASHBOARD, DashboardView::new);
        register(Role.TEACHER, Route.LEVELS_MANAGEMENT, NiveauView::new);
        register(Role.TEACHER, Route.COURSES_MANAGEMENT, CoursView::new);
        register(Role.TEACHER, Route.EXERCISES_MANAGEMENT, ExerciceView::new);
        register(Role.TEACHER, Route.TESTS_MANAGEMENT, TestView::new);

        // ======== ADMINISTRATEUR ========
        // ======== ADMINISTRATEUR ========
        register(Role.ADMIN, Route.DASHBOARD, AdminDashboardPage::new);
        register(Role.ADMIN, Route.USERS_MANAGEMENT, AdminUsersPage::new);
        register(Role.ADMIN, Route.TEACHERS_MANAGEMENT, AdminTeachersPage::new);
        register(Role.ADMIN, Route.LEARNERS_MANAGEMENT, AdminLearnersPage::new);
        register(Role.ADMIN, Route.SETTINGS, AdminSettingsPage::new);
        register(Role.ADMIN, Route.NOTIFICATIONS, AdminNotificationsPage::new);

        register(Role.LEARNER, Route.NOTIFICATIONS, AdminNotificationsPage::new);
        register(Role.TEACHER, Route.NOTIFICATIONS, AdminNotificationsPage::new);
        }


    private PageRegistry() {}

    private static void register(Role role, Route route, Supplier<? extends Node> factory) {
        PAGES.get(role).put(route, factory);
    }

    /** Renvoie la fabrique de la page, ou null si la page n'existe pas encore. */
    public static Supplier<? extends Node> find(Route route, Role role) {
        return PAGES.get(role).get(route);
    }
}