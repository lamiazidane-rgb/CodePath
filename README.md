# PYLO

PYLO est une plateforme desktop d’apprentissage de Python développée en Java 17 et JavaFX.

## Comptes de démonstration

Les comptes de démonstration sont définis dans [`DemoUserService.java`](src/main/java/com/pylo/data/DemoUserService.java) :

| Rôle | Identifiant | Mot de passe |
| --- | --- | --- |
| Apprenant | `learner@pylo.dev` | `PyloLearner123` |
| Enseignant | `lamia@pylo.com` | `123456` |
| Administrateur | `admin@pylo.dev` | `PyloAdmin123` |

Les mots de passe sont volontairement en clair uniquement pour ces données de démonstration locales. Une persistance réelle devra stocker des mots de passe hachés.

## Lancer le projet

```text
mvn javafx:run
```
