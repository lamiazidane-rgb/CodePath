package com.pylo.view;

import com.pylo.navigation.MenuEntry;
import com.pylo.navigation.MenuProvider;
import com.pylo.navigation.Role;
import com.pylo.navigation.Route;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Modele de navigation a 2 niveaux (menus directs + menus deroulants)
 * pour les espaces Enseignant et Etudiant.
 */
public final class NavigationMenuModel {

    /** Sous-element d'un menu deroulant (ou lien cible). */
    public record SubItem(
            String id,
            String label,
            String description,
            String icon,
            Route route,
            Object badge
    ) {}

    /** Entree de premier niveau dans la Topbar (acces direct ou menu deroulant). */
    public record NavGroup(
            String id,
            String label,
            String icon,
            Route directRoute,      // non null si acces direct (ex: Dashboard, Learners)
            Object badge,
            List<SubItem> children  // non vide si menu deroulant (ex: Teaching, My Learning...)
    ) {
        public boolean isDropdown() {
            return children != null && !children.isEmpty();
        }

        public boolean containsRoute(Route route) {
            if (route == null) {
                return false;
            }
            if (directRoute == route) {
                return true;
            }
            return children != null && children.stream().anyMatch(c -> c.route() == route);
        }
    }

    private NavigationMenuModel() {}

    /** Construit la structure de navigation adaptee au role courant. */
    public static List<NavGroup> groupsFor(Role role) {
        List<MenuEntry> providerEntries = MenuProvider.getMenu(role);

        if (isTeacherRole(role)) {
            return buildTeacherMenu(providerEntries);
        }
        if (isStudentRole(role)) {
            return buildStudentMenu(providerEntries);
        }

        // Autres roles (ex: Admin) : reprend directement les entrees de MenuProvider
        List<NavGroup> fallback = new ArrayList<>();
        for (MenuEntry e : providerEntries) {
            fallback.add(new NavGroup(
                    e.route().name(), e.title(), e.icon(), e.route(), e.badge(), List.of()
            ));
        }
        return fallback;
    }

    /** Retrouve le groupe parent qui contient la route courante. */
    public static NavGroup findGroupForRoute(Role role, Route route) {
        for (NavGroup group : groupsFor(role)) {
            if (group.containsRoute(route)) {
                return group;
            }
        }
        return null;
    }

    /* ==================== MENU ENSEIGNANT ==================== */

    private static List<NavGroup> buildTeacherMenu(List<MenuEntry> entries) {
        MenuEntry dashboard = findEntry(entries, Route.DASHBOARD, "dashboard", "tableau", "accueil");
        MenuEntry courses   = findEntry(entries, null, "course", "cours");
        MenuEntry levels    = findEntry(entries, null, "level", "niveau");
        MenuEntry exercises = findEntry(entries, null, "exerc", "tp", "pratiq");
        MenuEntry tests     = findEntry(entries, null, "test", "quiz", "exam", "eval");
        MenuEntry results   = findEntry(entries, null, "result", "note", "grade", "stat", "score");
        MenuEntry learners  = findEntry(entries, null, "learner", "student", "etudiant", "eleve", "apprenant", "classe");

        List<NavGroup> groups = new ArrayList<>();

        // 1. Dashboard - acces direct
        groups.add(new NavGroup(
                "dashboard", "Dashboard", "fth-grid",
                routeOf(dashboard, Route.DASHBOARD), badgeOf(dashboard), List.of()
        ));

        // 2. Teaching - Courses, Levels, Exercises
        groups.add(new NavGroup(
                "teaching", "Teaching", "fth-book-open",
                null, null,
                List.of(
                        sub("courses", "Courses", "Gerer vos cours et contenus", "fth-book", courses, "course", "cours"),
                        sub("levels", "Levels", "Organiser les niveaux pedagogiques", "fth-layers", levels, "level", "niveau"),
                        sub("exercises", "Exercises", "Creer et suivre les exercices", "fth-code", exercises, "exerc", "tp")
                )
        ));

        // 3. Assessment - Tests, Results
        groups.add(new NavGroup(
                "assessment", "Assessment", "fth-check-square",
                null, null,
                List.of(
                        sub("tests", "Tests", "Concevoir et planifier les evaluations", "fth-file-text", tests, "test", "quiz", "exam", "eval"),
                        sub("results", "Results", "Consulter les notes et resultats", "fth-bar-chart-2", results, "result", "note", "grade", "score")
                )
        ));

        // 4. Learners - acces direct
        Route learnersRoute = resolveRoute(learners, "learner", "student", "etudiant", "eleve", "apprenant", "classe");
        groups.add(new NavGroup(
                "learners", "Learners", "fth-users",
                learnersRoute, badgeOf(learners), List.of()
        ));

        return groups;
    }

    /* ==================== MENU ETUDIANT ==================== */

    private static List<NavGroup> buildStudentMenu(List<MenuEntry> entries) {
        MenuEntry dashboard   = findEntry(entries, Route.DASHBOARD, "dashboard", "tableau", "accueil");
        MenuEntry courses     = findEntry(entries, Route.MY_COURSES, "course", "cours", "formation");
        MenuEntry myLevels    = findEntry(entries, Route.MY_LEVELS, "level", "niveau", "parcours");
        MenuEntry exercises   = findEntry(entries, Route.MY_EXERCISES, "exerc", "tp", "pratiq");
        MenuEntry myResults   = findEntry(entries, Route.MY_PROGRESSION, "result", "note", "grade", "score", "progres");

        List<NavGroup> groups = new ArrayList<>();

        // 1. Dashboard
        groups.add(new NavGroup(
                "dashboard", "Dashboard", "fth-grid",
                routeOf(dashboard, Route.DASHBOARD), badgeOf(dashboard), List.of()
        ));

        // 2. My Learning - Formations, My Levels
        groups.add(new NavGroup(
                "my-learning", "My Learning", "fth-book-open",
                null, null,
                List.of(
                        sub("formations", "Formations", "Decouvrir les parcours des enseignants", "fth-book", courses, "course", "cours", "formation"),
                        sub("my-levels", "My Levels", "Suivre vos niveaux et progression", "fth-map", myLevels, "level", "niveau", "parcours")
                )
        ));

        // 3. Practice - My Exercises (acces direct)
        groups.add(new NavGroup(
                "practice", "Practice", "fth-terminal",
                routeOf(exercises, Route.MY_EXERCISES), badgeOf(exercises), List.of()
        ));

        // 4. My Results - acces direct
        groups.add(new NavGroup(
                "my-results", "My Results", "fth-award",
                routeOf(myResults, Route.MY_PROGRESSION), badgeOf(myResults), List.of()
        ));

        return groups;
    }

    /* ==================== RESOLUTION DES ROLES & ROUTES ==================== */

    private static SubItem sub(String id, String label, String desc, String icon,
                               MenuEntry entry, String... fallbackRouteKeywords) {
        return new SubItem(
                id,
                label,
                desc,
                icon,
                resolveRoute(entry, fallbackRouteKeywords),
                badgeOf(entry)
        );
    }

    private static boolean isTeacherRole(Role role) {
        String key = normalize(role.name() + " " + role.getLabel() + " " + role.getSpaceTitle());
        return key.contains("teach") || key.contains("enseign") || key.contains("prof") || key.contains("formateur");
    }

    private static boolean isStudentRole(Role role) {
        String key = normalize(role.name() + " " + role.getLabel() + " " + role.getSpaceTitle());
        return key.contains("stud") || key.contains("etud") || key.contains("eleve") || key.contains("learn") || key.contains("appren");
    }

    private static MenuEntry findEntry(List<MenuEntry> entries, Route exactRoute, String... keywords) {
        if (exactRoute != null) {
            for (MenuEntry e : entries) {
                if (e.route() == exactRoute) {
                    return e;
                }
            }
        }
        for (MenuEntry e : entries) {
            String hay = normalize(e.route().name() + " " + e.title());
            for (String kw : keywords) {
                if (hay.contains(kw)) {
                    return e;
                }
            }
        }
        return null;
    }

    private static Route resolveRoute(MenuEntry entry, String... keywords) {
        if (entry != null) {
            return entry.route();
        }
        for (Route r : Route.values()) {
            String hay = normalize(r.name());
            for (String kw : keywords) {
                if (hay.contains(kw)) {
                    return r;
                }
            }
        }
        return null;
    }

    private static Route routeOf(MenuEntry entry, Route fallback) {
        return entry != null ? entry.route() : fallback;
    }

    private static Object badgeOf(MenuEntry entry) {
        return entry != null ? entry.badge() : null;
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
