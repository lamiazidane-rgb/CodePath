package com.pylo.service;

import java.util.List;

/**
 * Contenu pédagogique affiché dans la vue apprenant d'un cours.
 * Les données sont simulées, comme le reste du parcours apprenant.
 */
public record LearnerCourseContent(
        List<String> objectives,
        List<LessonPart> lesson,
        List<CodeExample> examples,
        List<Resource> resources,
        List<Quiz> exercises
) {

    public record LessonPart(String title, String text, Diagram diagram) {
    }

    public record Diagram(String title, List<String> steps) {
    }

    public record CodeExample(String title, String language, String code, String explanation) {
    }

    public enum ResourceType { LINK, PDF, VIDEO, FILE }

    public record Resource(String title, String detail, ResourceType type) {
    }

    public record Quiz(String title, String prompt, List<String> choices, int correctIndex,
                       String explanation, boolean teacherReview) {
    }

    public static LearnerCourseContent forCourse(LearnerStation.Course course) {
        String title = course.title();
        return switch (title) {
            case "Variables et types" -> variables(course);
            case "Opérateurs et expressions" -> operators(course);
            case "Lire et afficher des données" -> inputOutput(course);
            case "Les conditions if / else" -> conditions(course);
            case "Conditions multiples" -> multipleConditions(course);
            case "Pièges et bonnes pratiques" -> conditionPitfalls(course);
            case "Les bases des boucles" -> loopBasics(course);
            case "La boucle for" -> forLoop(course);
            case "Boucles imbriquées & while" -> nestedLoops(course);
            case "Créer sa première fonction" -> firstFunction(course);
            case "Paramètres et valeurs de retour" -> functionParameters(course);
            case "Portée et réutilisation" -> scope(course);
            case "Cadrer le projet" -> projectScope(course);
            case "Construire et tester" -> buildAndTest(course);
            case "Livrer et présenter" -> deliver(course);
            default -> fallback(course);
        };
    }

    /* ============================ Stations 01 ============================ */

    private static LearnerCourseContent variables(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Déclarer une variable avec le bon type",
                        "Choisir entre int, double, boolean et String",
                        "Afficher une valeur dans la console"),
                List.of(
                        part("Une boîte nommée", course.content(),
                                diagram("Déclarer, affecter, utiliser",
                                        "type + nom", "= valeur", "utiliser le nom")),
                        part("Les types de base",
                                "int pour les entiers, double pour les décimaux, boolean pour vrai/faux "
                                        + "et String pour le texte. Choisir le bon type évite les erreurs "
                                        + "et rend le programme plus lisible.",
                                null)),
                List.of(
                        code("Déclarer et afficher", "Java",
                                """
                                int age = 12;
                                String prenom = "Lina";
                                System.out.println(prenom + " a " + age + " ans.");
                                """,
                                "La variable age stocke un entier, prenom stocke du texte. "
                                        + "Le + assemble les morceaux de la phrase."),
                        code("Modifier une valeur", "Java",
                                """
                                int score = 10;
                                score = score + 5;
                                System.out.println("Score : " + score);
                                """,
                                "Une variable peut changer de valeur. Ici, score passe de 10 à 15.")),
                List.of(
                        resource("Fiche mémo — Variables et types", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Les variables en 5 minutes", "Vidéo · 5 min", ResourceType.VIDEO),
                        resource("Documentation Java — types primitifs", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Le bon type", "Quel type choisir pour stocker un âge ?",
                                0, "Un âge est un nombre entier : int est le type adapté.",
                                "int", "String", "boolean", "double"),
                        qcm("Lire une déclaration", "Que contient la variable prenom après "
                                        + "String prenom = \"Lina\"; ?",
                                0, "La valeur affectée est le texte Lina.",
                                "Lina", "prenom", "String", "null"),
                        teacher("À toi d'écrire",
                                "Déclare ton prénom et ton âge, puis affiche une phrase qui les utilise.")));
    }

    private static LearnerCourseContent operators(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Utiliser les opérateurs arithmétiques",
                        "Comparer deux valeurs",
                        "Combiner des expressions"),
                List.of(
                        part("Calculer", course.content(),
                                diagram("Une expression produit un résultat",
                                        "opérandes", "opérateur", "résultat")),
                        part("Comparer",
                                "Les opérateurs de comparaison renvoient un boolean : ==, !=, <, >, <= et >=. "
                                        + "Ils sont indispensables pour construire des conditions.",
                                null)),
                List.of(
                        code("Calculs de base", "Java",
                                """
                                int a = 7;
                                int b = 3;
                                System.out.println(a + b);
                                System.out.println(a % b);
                                """,
                                "Le % donne le reste de la division. Ici, 7 % 3 vaut 1."),
                        code("Comparer deux valeurs", "Java",
                                """
                                int age = 20;
                                boolean majeur = age >= 18;
                                System.out.println(majeur);
                                """,
                                "La comparaison age >= 18 produit true ou false, stocké dans un boolean.")),
                List.of(
                        resource("Fiche mémo — Opérateurs", "PDF · 1 page", ResourceType.PDF),
                        resource("Vidéo — Calculer et comparer", "Vidéo · 4 min", ResourceType.VIDEO),
                        resource("Documentation Java — opérateurs", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Reste de division", "Combien vaut 7 % 3 ?",
                                0, "7 divisé par 3 donne 2 et il reste 1.",
                                "1", "2", "3", "0"),
                        qcm("Tester l'égalité", "Quel opérateur teste l'égalité ?",
                                0, "== compare deux valeurs, alors que = affecte une valeur.",
                                "==", "=", "!=", "=>"),
                        teacher("À toi d'écrire",
                                "Écris une expression qui vérifie si un nombre est pair, puis affiche le résultat.")));
    }

    private static LearnerCourseContent inputOutput(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Afficher un message dans la console",
                        "Lire une saisie utilisateur",
                        "Convertir et réutiliser une saisie"),
                List.of(
                        part("Afficher", course.content(),
                                diagram("Le trajet d'une saisie",
                                        "utilisateur", "Scanner", "variable", "affichage")),
                        part("Lire avec Scanner",
                                "La classe Scanner lit ce que l'utilisateur tape. nextInt() lit un entier, "
                                        + "nextLine() lit une ligne de texte. Pense à fermer le Scanner à la fin.",
                                null)),
                List.of(
                        code("Afficher un message", "Java",
                                """
                                System.out.println("Bonjour !");
                                System.out.print("Ton prénom : ");
                                """,
                                "println ajoute un retour à la ligne, print reste sur la même ligne."),
                        code("Lire un nombre", "Java",
                                """
                                Scanner scanner = new Scanner(System.in);
                                System.out.print("Ton âge : ");
                                int age = scanner.nextInt();
                                System.out.println("Tu as " + age + " ans.");
                                scanner.close();
                                """,
                                "La valeur tapée par l'utilisateur est stockée dans la variable age.")),
                List.of(
                        resource("Fiche mémo — Entrées / sorties", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Scanner pas à pas", "Vidéo · 6 min", ResourceType.VIDEO),
                        resource("Documentation Java — Scanner", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Lire une saisie", "Quelle classe permet de lire la saisie utilisateur ?",
                                0, "Scanner lit les données entrées dans la console.",
                                "Scanner", "Reader", "Input", "Console"),
                        qcm("Lire un entier", "Que fait nextInt() ?",
                                0, "nextInt() lit un nombre entier tapé par l'utilisateur.",
                                "Lit un entier", "Lit un texte", "Affiche un entier", "Ferme le programme"),
                        teacher("Programme interactif",
                                "Demande le prénom de l'utilisateur, lis sa réponse, puis affiche un message personnalisé.")));
    }

    /* ============================ Station 02 ============================ */

    private static LearnerCourseContent conditions(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Écrire une condition avec if",
                        "Exécuter un bloc différent avec else",
                        "Lire et comprendre une décision"),
                List.of(
                        part("Prendre une décision", course.content(),
                                diagram("Deux chemins possibles",
                                        "condition vraie", "bloc if", "sinon", "bloc else")),
                        part("La structure",
                                "if teste une condition. Si elle est vraie, le bloc est exécuté. "
                                        + "else propose un autre chemin quand la condition est fausse.",
                                null)),
                List.of(
                        code("Un premier if", "Java",
                                """
                                int age = 20;
                                if (age >= 18) {
                                    System.out.println("Majeur");
                                }
                                """,
                                "Le message s'affiche seulement si age est supérieur ou égal à 18."),
                        code("if / else", "Java",
                                """
                                int age = 15;
                                if (age >= 18) {
                                    System.out.println("Majeur");
                                } else {
                                    System.out.println("Mineur");
                                }
                                """,
                                "Un seul des deux blocs s'exécute : celui qui correspond à la condition.")),
                List.of(
                        resource("Fiche mémo — Conditions", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — if et else", "Vidéo · 5 min", ResourceType.VIDEO),
                        resource("Documentation Java — if / else", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Comprendre if", "Que fait le bloc if (age >= 18) ?",
                                0, "Le bloc s'exécute uniquement si la condition est vraie.",
                                "Il s'exécute si la condition est vraie",
                                "Il s'exécute toujours",
                                "Il compare deux textes",
                                "Il répète le bloc"),
                        qcm("Le cas contraire", "Quel mot introduit le cas contraire ?",
                                0, "else introduit le bloc exécuté quand la condition est fausse.",
                                "else", "then", "otherwise", "case"),
                        teacher("Majeur ou mineur",
                                "Écris un programme qui demande un âge et affiche Majeur ou Mineur.")));
    }

    private static LearnerCourseContent multipleConditions(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Enchaîner plusieurs else if",
                        "Combiner des conditions avec && et ||",
                        "Choisir la structure la plus lisible"),
                List.of(
                        part("Plusieurs cas", course.content(),
                                diagram("Tester les cas dans l'ordre",
                                        "cas 1", "sinon cas 2", "sinon cas 3", "sinon")),
                        part("Combiner des conditions",
                                "&& signifie ET : les deux conditions doivent être vraies. "
                                        + "|| signifie OU : une seule suffit. Les parenthèses rendent les priorités lisibles.",
                                null)),
                List.of(
                        code("else if", "Java",
                                """
                                int note = 14;
                                if (note >= 16) {
                                    System.out.println("Très bien");
                                } else if (note >= 12) {
                                    System.out.println("Bien");
                                } else {
                                    System.out.println("À revoir");
                                }
                                """,
                                "Les conditions sont testées dans l'ordre. Dès qu'une est vraie, les suivantes sont ignorées."),
                        code("Combiner avec &&", "Java",
                                """
                                int age = 20;
                                boolean permis = true;
                                if (age >= 18 && permis) {
                                    System.out.println("Peut conduire");
                                }
                                """,
                                "Les deux conditions doivent être vraies pour afficher le message.")),
                List.of(
                        resource("Fiche mémo — Conditions multiples", "PDF · 1 page", ResourceType.PDF),
                        resource("Vidéo — else if et opérateurs logiques", "Vidéo · 7 min", ResourceType.VIDEO),
                        resource("Documentation Java — opérateurs logiques", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Opérateur ET", "Quel opérateur signifie ET ?",
                                0, "&& exige que les deux conditions soient vraies.",
                                "&&", "||", "!", "=="),
                        qcm("Ordre des tests", "Quand else if est-il évalué ?",
                                0, "else if n'est évalué que si les conditions précédentes sont fausses.",
                                "Si les précédents sont faux",
                                "Toujours",
                                "Jamais",
                                "Avant le if"),
                        teacher("Classer une note",
                                "Écris un programme qui classe une note en Très bien, Bien, Passable ou À revoir.")));
    }

    private static LearnerCourseContent conditionPitfalls(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Distinguer = et ==",
                        "Ordonner les conditions du plus précis au plus général",
                        "Écrire des conditions faciles à relire"),
                List.of(
                        part("Les erreurs classiques", course.content(),
                                diagram("Vérifier avant d'exécuter",
                                        "condition claire", "ordre logique", "test", "correction")),
                        part("Le piège du =",
                                "Dans une condition, = affecte une valeur au lieu de comparer. "
                                        + "Utilise == pour tester l'égalité et place les cas les plus précis en premier.",
                                null)),
                List.of(
                        code("À éviter", "Java",
                                """
                                int age = 18;
                                if (age = 18) {
                                    System.out.println("Majeur");
                                }
                                """,
                                "Ce code ne compare pas : il tente d'affecter 18 à age. Le compilateur le refuse."),
                        code("Version correcte", "Java",
                                """
                                int age = 18;
                                if (age == 18) {
                                    System.out.println("Tout juste majeur");
                                } else if (age > 18) {
                                    System.out.println("Majeur");
                                } else {
                                    System.out.println("Mineur");
                                }
                                """,
                                "On teste d'abord le cas précis, puis les cas plus généraux.")),
                List.of(
                        resource("Fiche mémo — Pièges des conditions", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Relire ses conditions", "Vidéo · 4 min", ResourceType.VIDEO),
                        resource("Documentation Java — if", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Le bon opérateur", "Quel opérateur compare deux valeurs ?",
                                0, "== teste l'égalité. = affecte une valeur.",
                                "==", "=", ":=", "=>"),
                        qcm("Ordre des cas", "Dans quel ordre écrire les conditions ?",
                                0, "On commence par les cas les plus précis pour éviter les cas inaccessibles.",
                                "Du plus précis au plus général",
                                "Du plus général au plus précis",
                                "Au hasard",
                                "Par ordre alphabétique"),
                        teacher("Corriger le code",
                                "Voici un if qui utilise = au lieu de ==. Explique l'erreur et propose une correction.")));
    }

    /* ============================ Station 03 ============================ */

    private static LearnerCourseContent loopBasics(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Répéter des instructions avec une boucle",
                        "Utiliser while et sa condition",
                        "Éviter les boucles infinies"),
                List.of(
                        part("Répéter sans se fatiguer", course.content(),
                                diagram("Le cycle d'une boucle",
                                        "condition", "action", "mise à jour", "retour")),
                        part("La boucle while",
                                "while répète un bloc tant que sa condition est vraie. "
                                        + "Il faut modifier une variable dans la boucle pour pouvoir s'arrêter.",
                                null)),
                List.of(
                        code("Compter avec while", "Java",
                                """
                                int compteur = 1;
                                while (compteur <= 5) {
                                    System.out.println(compteur);
                                    compteur++;
                                }
                                """,
                                "La boucle affiche 1, 2, 3, 4 puis 5. compteur++ évite la boucle infinie."),
                        code("Somme avec for", "Java",
                                """
                                int somme = 0;
                                for (int i = 1; i <= 5; i++) {
                                    somme += i;
                                }
                                System.out.println(somme);
                                """,
                                "La boucle for parcourt les nombres de 1 à 5 et ajoute chacun à somme.")),
                List.of(
                        resource("Fiche mémo — Boucles", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — while et for", "Vidéo · 6 min", ResourceType.VIDEO),
                        resource("Documentation Java — boucles", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Rôle de while", "Que fait une boucle while ?",
                                0, "Elle répète un bloc tant que la condition reste vraie.",
                                "Répète tant que la condition est vraie",
                                "Exécute le bloc une seule fois",
                                "Compare deux textes",
                                "Crée une variable"),
                        qcm("Boucle infinie", "Que se passe-t-il si la condition reste toujours vraie ?",
                                0, "La boucle ne s'arrête jamais : c'est une boucle infinie.",
                                "La boucle est infinie",
                                "Le programme s'arrête",
                                "La condition devient fausse",
                                "Rien ne se passe"),
                        teacher("Compter jusqu'à 5",
                                "Écris une boucle qui affiche les nombres de 1 à 5, puis explique comment elle s'arrête.")));
    }

    private static LearnerCourseContent forLoop(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Écrire une boucle for complète",
                        "Contrôler le début, la fin et le pas",
                        "Parcourir une série de valeurs"),
                List.of(
                        part("La boucle for", course.content(),
                                diagram("Les trois réglages de for",
                                        "initialisation", "condition", "action", "incrément")),
                        part("Le bon compteur",
                                "for regroupe l'initialisation, la condition et l'incrément sur une seule ligne. "
                                        + "C'est la boucle idéale quand le nombre de répétitions est connu.",
                                null)),
                List.of(
                        code("Afficher une suite", "Java",
                                """
                                for (int i = 1; i <= 5; i++) {
                                    System.out.println(i);
                                }
                                """,
                                "i commence à 1, la boucle continue tant que i <= 5, puis i augmente de 1."),
                        code("Table de multiplication", "Java",
                                """
                                int table = 7;
                                for (int i = 1; i <= 10; i++) {
                                    System.out.println(table + " x " + i + " = " + (table * i));
                                }
                                """,
                                "La même boucle répète un calcul en changeant seulement la valeur de i.")),
                List.of(
                        resource("Fiche mémo — La boucle for", "PDF · 1 page", ResourceType.PDF),
                        resource("Vidéo — Maîtriser for", "Vidéo · 5 min", ResourceType.VIDEO),
                        resource("Documentation Java — for", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Nombre d'itérations", "Combien de fois s'exécute for (int i = 1; i <= 5; i++) ?",
                                0, "i prend les valeurs 1, 2, 3, 4 et 5 : cinq itérations.",
                                "5 fois", "4 fois", "6 fois", "Une seule fois"),
                        qcm("Rôle de i++", "Que fait i++ ?",
                                0, "i++ ajoute 1 à i après chaque passage.",
                                "Ajoute 1 à i", "Retire 1 à i", "Double i", "Arrête la boucle"),
                        teacher("La table de 7",
                                "Écris une boucle for qui affiche la table de multiplication de 7.")));
    }

    private static LearnerCourseContent nestedLoops(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Combiner deux boucles imbriquées",
                        "Utiliser while pour une condition inconnue",
                        "Construire des motifs et des parcours"),
                List.of(
                        part("Deux boucles, un motif", course.content(),
                                diagram("Boucle externe et boucle interne",
                                        "ligne", "colonne", "affichage", "ligne suivante")),
                        part("Choisir sa boucle",
                                "for est pratique quand le nombre de répétitions est connu. "
                                        + "while convient quand on répète jusqu'à une condition, sans savoir combien de fois.",
                                null)),
                List.of(
                        code("Un petit escalier", "Java",
                                """
                                for (int ligne = 1; ligne <= 3; ligne++) {
                                    for (int colonne = 1; colonne <= ligne; colonne++) {
                                        System.out.print("*");
                                    }
                                    System.out.println();
                                }
                                """,
                                "La boucle interne affiche les étoiles de la ligne, la boucle externe passe à la ligne suivante."),
                        code("while avec condition", "Java",
                                """
                                int energie = 3;
                                while (energie > 0) {
                                    System.out.println("Encore " + energie);
                                    energie--;
                                }
                                """,
                                "On répète jusqu'à ce que energie atteigne 0, sans connaître le nombre exact au départ.")),
                List.of(
                        resource("Fiche mémo — Boucles imbriquées", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Dessiner avec des boucles", "Vidéo · 8 min", ResourceType.VIDEO),
                        resource("Documentation Java — while", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Compter les passages", "Une boucle externe fait 3 tours et l'interne 4 tours. "
                                        + "Combien de fois le bloc interne s'exécute-t-il ?",
                                0, "3 × 4 = 12 : le bloc interne est exécuté douze fois.",
                                "12 fois", "7 fois", "4 fois", "3 fois"),
                        qcm("Choisir while", "Quand préférer while à for ?",
                                0, "while est utile quand on ne connaît pas le nombre d'itérations à l'avance.",
                                "Quand le nombre d'itérations est inconnu",
                                "Quand on connaît le nombre exact",
                                "Pour déclarer une variable",
                                "Pour comparer des textes"),
                        teacher("Dessiner un escalier",
                                "Écris deux boucles imbriquées qui affichent un escalier de 4 lignes d'étoiles.")));
    }

    /* ============================ Station 04 ============================ */

    private static LearnerCourseContent firstFunction(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Déclarer une fonction",
                        "Appeler une fonction",
                        "Regrouper du code réutilisable"),
                List.of(
                        part("Donner un nom à un bloc", course.content(),
                                diagram("Déclarer puis appeler",
                                        "déclaration", "appel", "exécution", "retour")),
                        part("Une fonction, un rôle",
                                "Une fonction porte un nom et réalise une tâche précise. "
                                        + "Elle rend le programme plus court et plus facile à corriger.",
                                null)),
                List.of(
                        code("Déclarer une fonction", "Java",
                                """
                                static void direBonjour() {
                                    System.out.println("Bonjour !");
                                }
                                """,
                                "void signifie que la fonction ne retourne aucune valeur."),
                        code("Appeler la fonction", "Java",
                                """
                                direBonjour();
                                direBonjour();
                                """,
                                "Le même bloc est exécuté deux fois sans le réécrire.")),
                List.of(
                        resource("Fiche mémo — Fonctions", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Première fonction", "Vidéo · 5 min", ResourceType.VIDEO),
                        resource("Documentation Java — méthodes", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Appeler une fonction", "Comment appelle-t-on une fonction nommée direBonjour() ?",
                                0, "On écrit son nom suivi de parenthèses : direBonjour();",
                                "direBonjour();", "call direBonjour", "direBonjour", "function direBonjour"),
                        qcm("Utilité", "À quoi sert une fonction ?",
                                0, "Elle regroupe un bloc réutilisable et nommé.",
                                "À réutiliser un bloc de code",
                                "À créer une boucle",
                                "À comparer des valeurs",
                                "À afficher la console"),
                        teacher("Créer une fonction",
                                "Crée une fonction qui affiche un message de bienvenue, puis appelle-la deux fois.")));
    }

    private static LearnerCourseContent functionParameters(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Passer des paramètres à une fonction",
                        "Retourner une valeur avec return",
                        "Utiliser le résultat d'une fonction"),
                List.of(
                        part("Faire circuler des informations", course.content(),
                                diagram("Entrer, calculer, sortir",
                                        "paramètres", "traitement", "return", "résultat")),
                        part("Paramètres et retour",
                                "Les paramètres sont les valeurs reçues par la fonction. "
                                        + "return renvoie un résultat à l'endroit où la fonction a été appelée.",
                                null)),
                List.of(
                        code("Une fonction avec paramètres", "Java",
                                """
                                static void saluer(String prenom) {
                                    System.out.println("Bonjour " + prenom);
                                }
                                saluer("Lina");
                                """,
                                "La valeur Lina est transmise au paramètre prenom."),
                        code("Retourner un résultat", "Java",
                                """
                                static int addition(int a, int b) {
                                    return a + b;
                                }
                                int resultat = addition(3, 4);
                                System.out.println(resultat);
                                """,
                                "La fonction retourne 7, stocké ensuite dans la variable resultat.")),
                List.of(
                        resource("Fiche mémo — Paramètres et retour", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — return expliqué", "Vidéo · 6 min", ResourceType.VIDEO),
                        resource("Documentation Java — return", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Rôle de return", "Que fait return dans une fonction ?",
                                0, "return renvoie une valeur et termine la fonction.",
                                "Renvoie une valeur et termine la fonction",
                                "Affiche une valeur",
                                "Crée une variable",
                                "Répète la fonction"),
                        qcm("Nombre de retours", "Combien de valeurs une fonction peut-elle retourner avec return ?",
                                0, "Une fonction retourne une seule valeur (ou aucune avec void).",
                                "Une seule", "Deux", "Trois", "Autant que voulu"),
                        teacher("Calculer un carré",
                                "Écris une fonction qui reçoit un nombre et retourne son carré.")));
    }

    private static LearnerCourseContent scope(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Comprendre la portée d'une variable",
                        "Éviter les variables globales inutiles",
                        "Réutiliser une fonction sans conflit"),
                List.of(
                        part("Où vit une variable ?", course.content(),
                                diagram("La portée suit les blocs",
                                        "bloc", "variable locale", "fin du bloc", "variable oubliée")),
                        part("Des blocs indépendants",
                                "Une variable déclarée dans une fonction ou un bloc n'existe que dans ce bloc. "
                                        + "Cela évite les conflits et rend le code plus prévisible.",
                                null)),
                List.of(
                        code("Variable locale", "Java",
                                """
                                static void afficherScore() {
                                    int score = 10;
                                    System.out.println(score);
                                }
                                """,
                                "score n'existe que dans la fonction afficherScore."),
                        code("Réutiliser sans conflit", "Java",
                                """
                                static int doubler(int valeur) {
                                    return valeur * 2;
                                }
                                int a = doubler(4);
                                int b = doubler(7);
                                """,
                                "Chaque appel possède ses propres paramètres et son propre résultat.")),
                List.of(
                        resource("Fiche mémo — Portée", "PDF · 1 page", ResourceType.PDF),
                        resource("Vidéo — Variables locales", "Vidéo · 5 min", ResourceType.VIDEO),
                        resource("Documentation Java — portée", "Lien externe", ResourceType.LINK)),
                List.of(
                        qcm("Visibilité", "Où une variable déclarée dans une fonction est-elle visible ?",
                                0, "Elle reste locale à cette fonction.",
                                "Dans la fonction uniquement",
                                "Partout dans le programme",
                                "Dans les autres fonctions",
                                "Dans la console"),
                        qcm("Variables globales", "Pourquoi éviter les variables globales inutiles ?",
                                0, "Elles peuvent créer des conflits et des effets de bord difficiles à suivre.",
                                "Elles rendent le code plus difficile à suivre",
                                "Elles sont interdites en Java",
                                "Elles ralentissent toujours le programme",
                                "Elles suppriment les fonctions"),
                        teacher("Refactoriser",
                                "Transforme un bloc de code qui utilise une variable globale en une fonction avec paramètre.")));
    }

    /* ============================ Station 05 ============================ */

    private static LearnerCourseContent projectScope(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Transformer une idée en plan clair",
                        "Définir les fonctionnalités essentielles",
                        "Découper le projet en petites étapes"),
                List.of(
                        part("Partir d'une idée", course.content(),
                                diagram("Du besoin au livrable",
                                        "idée", "besoins", "étapes", "livrable")),
                        part("Un plan utile",
                                "Un bon plan liste ce que le programme doit faire, ce qu'il ne fait pas encore, "
                                        + "et l'ordre dans lequel construire les fonctionnalités.",
                                null)),
                List.of(
                        code("Plan en pseudo-code", "Texte",
                                """
                                1. Demander le nom de l'utilisateur
                                2. Afficher un message personnalisé
                                3. Proposer un choix
                                4. Afficher le résultat
                                """,
                                "Le pseudo-code décrit les étapes sans entrer dans la syntaxe Java."),
                        code("Découper en fonctions", "Java",
                                """
                                static void demanderNom() { }
                                static void afficherAccueil() { }
                                static void proposerChoix() { }
                                """,
                                "Chaque fonction correspond à une étape du plan.")),
                List.of(
                        resource("Fiche mémo — Cadrer un projet", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Du besoin au plan", "Vidéo · 6 min", ResourceType.VIDEO),
                        resource("Modèle — Fiche projet", "Fichier · à compléter", ResourceType.FILE)),
                List.of(
                        qcm("Première étape", "Que fait-on en premier dans un projet ?",
                                0, "On clarifie le besoin avant de coder.",
                                "Définir le besoin", "Écrire le code", "Choisir les couleurs", "Tester"),
                        qcm("Pourquoi découper", "Pourquoi découper le projet en étapes ?",
                                0, "Des étapes courtes permettent d'avancer et de vérifier plus facilement.",
                                "Pour avancer par petites étapes vérifiables",
                                "Pour écrire plus de code",
                                "Pour éviter les tests",
                                "Pour supprimer les fonctions"),
                        teacher("Décrire son projet",
                                "Décris ton projet en trois étapes : le besoin, les fonctionnalités, le résultat attendu.")));
    }

    private static LearnerCourseContent buildAndTest(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Construire le programme par étapes",
                        "Tester chaque fonctionnalité",
                        "Corriger les erreurs méthodiquement"),
                List.of(
                        part("Construire puis vérifier", course.content(),
                                diagram("Le cycle de construction",
                                        "coder", "tester", "corriger", "valider")),
                        part("Tester petit",
                                "Un test vérifie un comportement précis. Tester après chaque petite étape "
                                        + "permet de trouver l'erreur au moment où elle apparaît.",
                                null)),
                List.of(
                        code("Un test simple", "Java",
                                """
                                int resultat = addition(2, 3);
                                System.out.println(resultat == 5 ? "OK" : "Erreur");
                                """,
                                "Le test compare le résultat attendu au résultat obtenu."),
                        code("Afficher pour comprendre", "Java",
                                """
                                int total = 0;
                                for (int i = 1; i <= 3; i++) {
                                    total += i;
                                    System.out.println("i=" + i + " total=" + total);
                                }
                                """,
                                "Afficher les valeurs intermédiaires aide à repérer une erreur de calcul.")),
                List.of(
                        resource("Fiche mémo — Tester son code", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Lire un message d'erreur", "Vidéo · 7 min", ResourceType.VIDEO),
                        resource("Checklist — Tests de base", "Fichier · 1 page", ResourceType.FILE)),
                List.of(
                        qcm("Quand tester", "Quand faut-il tester ?",
                                0, "Après chaque petite étape, pour localiser rapidement les erreurs.",
                                "Après chaque petite étape",
                                "Seulement à la fin",
                                "Jamais",
                                "Avant d'écrire le code"),
                        qcm("Face à une erreur", "Que faire face à un message d'erreur ?",
                                0, "Lire le message, repérer la ligne et isoler le problème.",
                                "Lire le message et isoler le problème",
                                "Supprimer tout le code",
                                "Ignorer le message",
                                "Changer de langage"),
                        teacher("Plan de test",
                                "Écris trois tests qui vérifient le bon fonctionnement de ton programme.")));
    }

    private static LearnerCourseContent deliver(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Préparer une version finale",
                        "Présenter les choix techniques",
                        "Recueillir des retours utiles"),
                List.of(
                        part("Finaliser et présenter", course.content(),
                                diagram("De la version finale au retour",
                                        "finaliser", "documenter", "présenter", "améliorer")),
                        part("Une démonstration claire",
                                "Une bonne présentation montre le problème, la solution, une démonstration courte "
                                        + "et les choix techniques importants.",
                                null)),
                List.of(
                        code("Structure d'un README", "Texte",
                                """
                                # Mon projet
                                - Objectif
                                - Fonctionnalités
                                - Comment lancer
                                - Ce que j'ai appris
                                """,
                                "Le README permet à une autre personne de comprendre et de lancer le projet."),
                        code("Scénario de démonstration", "Texte",
                                """
                                1. Ouvrir le programme
                                2. Saisir un exemple simple
                                3. Montrer le résultat attendu
                                4. Expliquer un choix technique
                                """,
                                "Un scénario court évite de se perdre pendant la présentation.")),
                List.of(
                        resource("Fiche mémo — Présenter un projet", "PDF · 2 pages", ResourceType.PDF),
                        resource("Vidéo — Une démo en 3 minutes", "Vidéo · 3 min", ResourceType.VIDEO),
                        resource("Modèle — README", "Fichier · à compléter", ResourceType.FILE)),
                List.of(
                        qcm("Contenu d'une démo", "Que doit contenir une présentation de projet ?",
                                0, "L'objectif, une démonstration et les choix techniques importants.",
                                "Objectif, démo et choix techniques",
                                "Uniquement le code",
                                "Uniquement les couleurs",
                                "Rien, il suffit de lancer le programme"),
                        qcm("Utilité du README", "Pourquoi documenter le projet ?",
                                0, "Pour le rendre compréhensible et reproductible par quelqu'un d'autre.",
                                "Pour le rendre compréhensible",
                                "Pour allonger le code",
                                "Pour éviter les tests",
                                "Pour cacher les erreurs"),
                        teacher("Préparer sa démo",
                                "Prépare un scénario de démonstration en quatre étapes pour ton projet.")));
    }

    /* ============================ Fallback ============================ */

    private static LearnerCourseContent fallback(LearnerStation.Course course) {
        return new LearnerCourseContent(
                List.of("Comprendre les notions clés du cours",
                        "Appliquer ces notions dans un exemple",
                        "Vérifier ses acquis avec un exercice"),
                List.of(part(course.title(), course.content(), null)),
                List.of(code("Exemple", "Java", "System.out.println(\"À toi de jouer !\");",
                        "Utilise cet exemple comme point de départ.")),
                List.of(resource("Fiche mémo", "PDF · 1 page", ResourceType.PDF),
                        resource("Vidéo du cours", "Vidéo", ResourceType.VIDEO),
                        resource("Documentation", "Lien externe", ResourceType.LINK)),
                List.of(qcm("Vérifier", "Que faut-il faire pour progresser ?",
                                0, "Pratiquer régulièrement est la meilleure façon d'apprendre.",
                                "Pratiquer", "Lire seulement", "Ignorer les erreurs", "Sauter les exercices"),
                        teacher("À toi d'écrire", "Résume ce cours en trois phrases, puis donne un exemple.")));
    }

    /* ============================ Helpers ============================ */

    private static LessonPart part(String title, String text, Diagram diagram) {
        return new LessonPart(title, text, diagram);
    }

    private static Diagram diagram(String title, String... steps) {
        return new Diagram(title, List.of(steps));
    }

    private static CodeExample code(String title, String language, String code, String explanation) {
        return new CodeExample(title, language, code, explanation);
    }

    private static Resource resource(String title, String detail, ResourceType type) {
        return new Resource(title, detail, type);
    }

    private static Quiz qcm(String title, String prompt, int correctIndex, String explanation, String... choices) {
        return new Quiz(title, prompt, List.of(choices), correctIndex, explanation, false);
    }

    private static Quiz teacher(String title, String prompt) {
        return new Quiz(title, prompt, List.of(), -1, "", true);
    }
}
