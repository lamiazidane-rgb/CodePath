package com.pylo.view.pages.admin;

import com.pylo.navigation.Route;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Passerelle vers la navigation de l'application.
 *
 * <p>L'espace administrateur ne connaît pas l'implémentation du service de
 * navigation : on cherche la première méthode publique de signature
 * {@code (Route)} exposée par ce service, puis on l'appelle. Si la signature du
 * projet est différente, il suffit d'ajouter le nom de la classe ou de la
 * méthode dans {@link #CANDIDATES} / {@link #METHODS}.</p>
 */
final class AdminNavigation {

    private static final String[] CANDIDATES = {
            "com.pylo.navigation.NavigationService",
            "com.pylo.navigation.Navigator",
            "com.pylo.navigation.Navigation",
    };

    private static final String[] METHODS = {
            "navigate", "navigateTo", "go", "goTo", "show", "showPage", "open", "setPage",
    };

    private static Method method;
    private static Object target;
    private static boolean resolved;

    private AdminNavigation() {
    }

    /** Ouvre la page associée à la route demandée. */
    static void go(Route route) {
        if (!resolved) {
            resolve();
        }
        if (method == null) {
            System.err.println("[ADMIN] Navigation non branchée : aucune méthode (Route) trouvée sur "
                    + String.join(" / ", CANDIDATES));
            return;
        }
        try {
            method.invoke(target, route);
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.err.println("[ADMIN] Navigation vers " + route + " impossible : " + e);
        }
    }

    private static void resolve() {
        resolved = true;

        for (String className : CANDIDATES) {
            Class<?> service;
            try {
                service = Class.forName(className);
            } catch (ClassNotFoundException e) {
                continue;
            }

            for (Method candidate : service.getMethods()) {
                if (candidate.getParameterCount() != 1
                        || !candidate.getParameterTypes()[0].isAssignableFrom(Route.class)
                        || !matches(candidate.getName())) {
                    continue;
                }

                boolean isStatic = Modifier.isStatic(candidate.getModifiers());
                Object owner = isStatic ? null : instance(service);
                if (!isStatic && owner == null) {
                    continue;
                }

                method = candidate;
                target = owner;
                return;
            }
        }
    }

    private static boolean matches(String name) {
        for (String wanted : METHODS) {
            if (wanted.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    /** Récupère l'instance du service : champ statique, getInstance() ou constructeur vide. */
    private static Object instance(Class<?> service) {
        for (Field field : service.getFields()) {
            if (!Modifier.isStatic(field.getModifiers())
                    || !service.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                Object value = field.get(null);
                if (value != null) {
                    return value;
                }
            } catch (ReflectiveOperationException ignored) {
                // on tente la solution suivante
            }
        }

        try {
            Method getter = service.getMethod("getInstance");
            if (Modifier.isStatic(getter.getModifiers())) {
                Object value = getter.invoke(null);
                if (value != null) {
                    return value;
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // on tente la solution suivante
        }

        try {
            return service.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
