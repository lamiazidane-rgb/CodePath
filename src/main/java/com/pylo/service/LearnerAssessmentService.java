package com.pylo.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Etat et logique du test d'une station cote apprenant.
 * Conserve la tentative en cours, les reponses et le dernier resultat.
 */
public final class LearnerAssessmentService {

    private static final LearnerAssessmentService INSTANCE = new LearnerAssessmentService();

    public enum Launch { TEST, RESULT, UNAVAILABLE }

    public enum ResultStatus { VALIDATED, FAILED, WAITING }

    public enum QuestionType { QCM, CODE }

    public record Choice(String id, String text) {
    }

    public record Question(
            String prompt,
            QuestionType type,
            int points,
            List<Choice> choices,
            String correctChoiceId,
            String helper
    ) {
        public boolean qcm() {
            return type == QuestionType.QCM;
        }
    }

    public record TestDefinition(
            String stationNumber,
            String title,
            int threshold,
            int totalPoints,
            int attemptsAllowed,
            int durationSeconds,
            long retryDelaySeconds,
            String finalFailureRule,
            List<Question> questions
    ) {
    }

    public record AttemptResult(
            ResultStatus status,
            String stationNumber,
            String stationName,
            String testTitle,
            int score,
            int autoScore,
            int threshold,
            int totalPoints,
            int correctAnswers,
            int autoQuestionCount,
            int totalQuestions,
            int wrongAnswers,
            long timeUsedSeconds,
            int attemptNumber,
            int attemptsAllowed,
            int attemptsRemaining,
            LocalDateTime submittedAt,
            LocalDateTime retryAt,
            boolean manualReview,
            String finalFailureRule
    ) {
    }

    private final LearnerStationService stationService = LearnerStationService.getInstance();
    private final DashboardState dashboardState = DashboardState.getInstance();

    private TestDefinition definition;
    private LearnerStation station;
    private int attemptNumber;
    private final Map<Integer, String> answers = new HashMap<>();
    private final List<AttemptResult> history = new ArrayList<>();
    private Instant startedAt;
    private boolean active;
    private AttemptResult lastResult;

    private LearnerAssessmentService() {
        seedHistory();
    }

    public static LearnerAssessmentService getInstance() {
        return INSTANCE;
    }

    /* ---------- Etat courant ---------- */

    public TestDefinition getDefinition() {
        return definition;
    }

    public LearnerStation getStation() {
        return station;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }

    public boolean isActive() {
        return active;
    }

    public AttemptResult getLastResult() {
        return lastResult;
    }

    public List<AttemptResult> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public void showResult(AttemptResult result) {
        if (result != null) {
            lastResult = result;
        }
    }

    public int totalQuestions() {
        return definition != null ? definition.questions().size() : 0;
    }

    public boolean hasAnswer(int index) {
        String value = answers.get(index);
        return value != null && !value.isBlank();
    }

    public String getAnswer(int index) {
        return answers.getOrDefault(index, "");
    }

    public void answer(int index, String value) {
        if (!active) {
            return;
        }
        if (value == null || value.isBlank()) {
            answers.remove(index);
        } else {
            answers.put(index, value);
        }
    }

    public int answeredCount() {
        if (definition == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < definition.questions().size(); i++) {
            if (hasAnswer(i)) {
                count++;
            }
        }
        return count;
    }

    public int unansweredCount() {
        return Math.max(0, totalQuestions() - answeredCount());
    }

    public long elapsedSeconds() {
        if (startedAt == null) {
            return 0;
        }
        return Math.max(0, Duration.between(startedAt, Instant.now()).getSeconds());
    }

    public long remainingSeconds() {
        if (!active || definition == null || definition.durationSeconds() <= 0) {
            return -1;
        }
        return Math.max(0, definition.durationSeconds() - elapsedSeconds());
    }

    public boolean canRetry() {
        return lastResult != null
                && lastResult.status() == ResultStatus.FAILED
                && lastResult.attemptsRemaining() > 0
                && (lastResult.retryAt() == null || !LocalDateTime.now().isBefore(lastResult.retryAt()));
    }

    public boolean hasExhaustedAttempts(LearnerStation requestedStation) {
        return requestedStation != null
                && lastResult != null
                && lastResult.stationNumber().equals(requestedStation.number())
                && lastResult.status() == ResultStatus.FAILED
                && lastResult.attemptsRemaining() <= 0;
    }

    public long retryWaitSeconds() {
        if (lastResult == null || lastResult.retryAt() == null) {
            return 0;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(lastResult.retryAt())) {
            return 0;
        }
        return Math.max(1, Duration.between(now, lastResult.retryAt()).getSeconds());
    }

    /* ---------- Navigation ---------- */

    public Launch openFor(LearnerStation requestedStation) {
        if (requestedStation == null || definitionFor(requestedStation) == null) {
            return Launch.UNAVAILABLE;
        }

        if (active && station != null && station.number().equals(requestedStation.number())) {
            return Launch.TEST;
        }

        if (lastResult != null && lastResult.stationNumber().equals(requestedStation.number())) {
            if (lastResult.status() == ResultStatus.FAILED && canRetry()) {
                begin(requestedStation, lastResult.attemptNumber() + 1);
                return Launch.TEST;
            }
            return Launch.RESULT;
        }

        begin(requestedStation, 1);
        return Launch.TEST;
    }

    public boolean startRetry() {
        if (!canRetry()) {
            return false;
        }
        LearnerStation current = findStation(lastResult.stationNumber());
        if (current == null || definitionFor(current) == null) {
            return false;
        }
        begin(current, lastResult.attemptNumber() + 1);
        return true;
    }

    /* ---------- Soumission ---------- */

    public AttemptResult submit() {
        if (!active || definition == null || station == null) {
            return lastResult;
        }

        long timeUsed = definition.durationSeconds() > 0
                ? Math.min(elapsedSeconds(), definition.durationSeconds())
                : elapsedSeconds();
        LocalDateTime submittedAt = LocalDateTime.now();

        int autoScore = 0;
        int correctAnswers = 0;
        int autoQuestionCount = 0;
        int wrongAnswers = 0;
        boolean manualAnswer = false;

        for (int i = 0; i < definition.questions().size(); i++) {
            Question question = definition.questions().get(i);
            String value = answers.get(i);

            if (question.qcm()) {
                autoQuestionCount++;
                if (value != null && value.equals(question.correctChoiceId())) {
                    autoScore += question.points();
                    correctAnswers++;
                } else {
                    wrongAnswers++;
                    dashboardState.addFoundObject(new FoundObject(
                            FoundObject.Type.TEST,
                            station.number(),
                            station.name(),
                            null,
                            question.prompt(),
                            submittedAt,
                            FoundObject.Status.TO_RECOVER));
                }
            } else if (value != null && !value.isBlank()) {
                manualAnswer = true;
            }
        }

        ResultStatus status;
        if (manualAnswer) {
            status = ResultStatus.WAITING;
        } else if (autoScore >= definition.threshold()) {
            status = ResultStatus.VALIDATED;
        } else {
            status = ResultStatus.FAILED;
        }

        int attemptsRemaining = Math.max(0, definition.attemptsAllowed() - attemptNumber);
        LocalDateTime retryAt = status == ResultStatus.FAILED
                && attemptsRemaining > 0
                && definition.retryDelaySeconds() > 0
                ? submittedAt.plusSeconds(definition.retryDelaySeconds())
                : null;

        AttemptResult result = new AttemptResult(
                status,
                station.number(),
                station.name(),
                definition.title(),
                autoScore,
                autoScore,
                definition.threshold(),
                definition.totalPoints(),
                correctAnswers,
                autoQuestionCount,
                definition.questions().size(),
                wrongAnswers,
                timeUsed,
                attemptNumber,
                definition.attemptsAllowed(),
                attemptsRemaining,
                submittedAt,
                retryAt,
                manualAnswer,
                definition.finalFailureRule()
        );

        active = false;
        lastResult = result;
        history.add(0, result);

        switch (status) {
            case VALIDATED -> {
                dashboardState.addActivity("Test validé - Station " + station.number(), ActivityType.TEST);
                dashboardState.markFoundObjectsRecovered(FoundObject.Type.TEST, station.number());
                stationService.markStationValidated(station);
                station = findStation(station.number());
            }
            case WAITING -> {
                dashboardState.addActivity("Test envoyé pour correction - Station " + station.number(), ActivityType.TEST);
                stationService.markStationWaiting(station);
                station = findStation(station.number());
            }
            case FAILED -> {
                dashboardState.addActivity("Test échoué - Station " + station.number(), ActivityType.TEST);
                stationService.markStationFailed(station);
                station = findStation(station.number());
            }
        }

        return result;
    }

    /* ---------- Construction ---------- */

    private void begin(LearnerStation requestedStation, int attempt) {
        LearnerStation current = findStation(requestedStation.number());
        station = current != null ? current : requestedStation;
        definition = definitionFor(station);
        attemptNumber = attempt;
        answers.clear();
        startedAt = Instant.now();
        active = true;
        lastResult = null;
    }

    private LearnerStation findStation(String number) {
        return stationService.getStations().stream()
                .filter(candidate -> candidate.number().equals(number))
                .findFirst()
                .orElse(null);
    }

    private TestDefinition definitionFor(LearnerStation candidate) {
        if (candidate != null && "03".equals(candidate.number())) {
            return buildLoopsTest(candidate);
        }
        return null;
    }

    private TestDefinition buildLoopsTest(LearnerStation candidate) {
        List<Question> questions = List.of(
                qcm("Quelle boucle répète une action tant qu'une condition est vraie ?",
                        "while", "while", "for", "if", "switch"),
                qcm("Combien de fois s'exécute la boucle for (int i = 0; i < 3; i++) ?",
                        "3 fois", "2 fois", "3 fois", "4 fois", "Une infinité de fois"),
                qcm("Que fait l'instruction break dans une boucle ?",
                        "Sortir immédiatement de la boucle", "Passer au tour suivant", "Sortir immédiatement de la boucle",
                        "Redémarrer la boucle à zéro", "Rien du tout"),
                qcm("Quel risque évite-t-on avec une condition de sortie correcte ?",
                        "La boucle infinie", "La boucle infinie", "Une erreur de syntaxe", "Une variable non déclarée",
                        "Un import inutile"),
                qcm("Que fait l'instruction continue dans une boucle ?",
                        "Passer au tour suivant", "Sortir de la boucle", "Passer au tour suivant",
                        "Arrêter le programme", "Rien du tout"),
                qcm("Quelle boucle est la plus adaptée quand on connaît le nombre de répétitions ?",
                        "for", "for", "while", "do while", "if"),
                qcm("Que se passe-t-il si la condition d'une boucle while reste toujours vraie ?",
                        "La boucle infinie", "La boucle s'arrête seule", "La boucle infinie",
                        "Le programme compile mais ne démarre pas", "La condition est ignorée"),
                qcm("Quelle instruction permet de sortir immédiatement d'une boucle ?",
                        "break", "continue", "return", "break", "skip"),
                qcm("Combien de fois affiche-t-on Bonjour avec for (int i = 0; i < 5; i++) ?",
                        "5 fois", "4 fois", "5 fois", "6 fois", "Une infinité de fois"),
                new Question(
                        "Écris une boucle for qui affiche les nombres de 1 à 5.",
                        QuestionType.CODE,
                        2,
                        List.of(),
                        null,
                        "Cet exercice de code sera corrigé par l'enseignant."
                )
        );

        return new TestDefinition(
                candidate.number(),
                "Test de la station " + candidate.number() + " - " + candidate.name(),
                14,
                20,
                3,
                600,
                0,
                "Après 3 échecs, contacte ton enseignant : une nouvelle évaluation pourra être planifiée avec lui.",
                questions
        );
    }

    private void seedHistory() {
        LocalDateTime now = LocalDateTime.now();
        history.add(new AttemptResult(ResultStatus.FAILED, "03", "Boucles",
                "Test de la station 03 - Boucles", 10, 10, 14, 20, 5, 9, 10, 4, 520, 1, 3, 2,
                now.minusDays(3), null, true,
                "Après 3 échecs, contacte ton enseignant : une nouvelle évaluation pourra être planifiée avec lui."));
        history.add(new AttemptResult(ResultStatus.VALIDATED, "02", "Conditions",
                "Test de la station 02 - Conditions", 16, 16, 14, 20, 8, 10, 10, 2, 430, 1, 3, 2,
                now.minusDays(9), null, false,
                "Après 3 échecs, contacte ton enseignant : une nouvelle évaluation pourra être planifiée avec lui."));
    }

    private Question qcm(String prompt, String correctLabel, String... labels) {
        List<Choice> choices = new java.util.ArrayList<>();
        String correctChoiceId = null;
        for (int i = 0; i < labels.length; i++) {
            String id = String.valueOf((char) ('a' + i));
            choices.add(new Choice(id, labels[i]));
            if (labels[i].equals(correctLabel)) {
                correctChoiceId = id;
            }
        }
        if (correctChoiceId == null) {
            throw new IllegalArgumentException("Bonne réponse introuvable : " + correctLabel);
        }
        return new Question(prompt, QuestionType.QCM, 2, List.copyOf(choices), correctChoiceId, null);
    }
}
