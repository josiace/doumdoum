# DoumEDT — Emploi du temps avec alarmes d'examen

Application Android (Kotlin) de gestion d'emploi du temps avec alarmes intégrées.

## Fonctionnalités

- **Événements** : titre, matière, salle, enseignant, date, heure de début/fin
- **Alarme exacte** à l'heure de chaque événement (notification + son)
- **Mode examen** : un événement marqué « Examen » déclenche des rappels automatiques
  24 h, 1 h et 15 min avant, plus l'alarme à l'heure exacte (canal de notification haute priorité)
- **Vue semaine** : liste groupée par jour avec badge d'examen
- **Vue mois** : calendrier avec pastilles colorées (rouge = examen) ; appui sur un jour
  pour voir ses événements
- **Personnalisation** : 8 couleurs par événement, thème clair/sombre automatique
- **Persistance** : base de données Room ; alarmes reprogrammées automatiquement après
  redémarrage du téléphone et changement d'heure/fuseau

## Compilation

Ouvrir le projet dans **Android Studio** (Koala ou plus récent recommandé) :

1. `File > Open` et sélectionner le dossier du projet
2. Laisser Gradle synchroniser (téléchargement automatique des dépendances)
3. `Run > Run 'app'` sur un appareil ou émulateur Android 8.0+ (API 26+)

En ligne de commande : `./gradlew assembleDebug`

## Permissions requises

| Permission | Usage |
|---|---|
| `POST_NOTIFICATIONS` | Afficher les notifications (Android 13+) |
| `SCHEDULE_EXACT_ALARM` | Sonnerie à l'heure exacte (Android 12+) |
| `RECEIVE_BOOT_COMPLETED` | Reprogrammer les alarmes après redémarrage |

Au premier lancement, l'application demande l'autorisation des notifications et
propose d'activer les « Alarmes et rappels » exactes si nécessaire.

## Structure

```
app/src/main/java/com/doumdoum/edt/
├── MainActivity.kt          # Navigation semaine/mois + permissions
├── data/                    # Room : entité, DAO, base de données
├── alarm/                   # AlarmScheduler, AlarmReceiver, BootReceiver, notifications
└── ui/                      # WeekFragment, MonthFragment, EventEditActivity, adaptateurs
```
