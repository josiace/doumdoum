# DECEL — Application mobile (EdTech + emploi du temps)

Application Android officielle (Kotlin) de la plateforme **DECEL** : connexion au compte,
wallet DC, packs, examens, cours/TD — avec un **emploi du temps intégré** et des alarmes
pour les événements marqués comme examen.

## Fonctionnalités DECEL

- **Authentification** : connexion et inscription (email, mot de passe, profil) sur
  l'API mobile DECEL
- **Accueil** : profil (niveau, XP), solde DC en temps réel, code de parrainage
  (copie en un appui), déconnexion
- **Examens** : liste des examens DECEL, historique des sessions (scores ✅/❌) et
  ajout d'un examen à l'emploi du temps en un appui
- **Cours & TD** : consultation des contenus (prix DC, acheté ou non, auteur)
- **Wallet** : solde DC, application de code de recharge, packs disponibles,
  commande (Orange Money, Wave, virement, espèces) et suivi des commandes,
  historique des transactions
- **Emploi du temps intégré** : onglet Semaine / Mois

## Fonctionnalités emploi du temps

- **Événements** : titre, matière, salle, enseignant, date, heure de début/fin
- **Alarme exacte** à l'heure de chaque événement (notification + son)
- **Mode examen** : rappels automatiques 24 h, 1 h et 15 min avant, plus l'alarme
  à l'heure exacte (canal de notification haute priorité)
- **Sonnerie personnalisée** : choix d'une sonnerie par événement
- **Vue semaine** : liste groupée par jour avec badge d'examen
- **Vue mois** : calendrier avec pastilles colorées (rouge = examen)
- **Personnalisation** : 8 couleurs par événement, thème clair/sombre automatique
- **Persistance** : base Room ; alarmes reprogrammées après redémarrage du téléphone
  et changement d'heure/fuseau

## Installation

1. Télécharger l'APK depuis les [artefacts GitHub Actions](https://github.com/josiace/doumdoum/actions)
2. L'installer sur un appareil Android 8.0+ (API 26+) en autorisant
   « Installer des applications inconnues » pour le navigateur / gestionnaire de fichiers
3. Se connecter avec un compte DECEL (ou créer un compte depuis l'application)

> **Note** : l'application s'appelle « DECEL » (identifiant `com.decel.mobile`).
> Une ancienne installation « DoumEDT » reste séparée et peut être désinstallée.

## Compilation

Ouvrir le projet dans **Android Studio** : `File > Open`, laisser Gradle synchroniser,
puis `Run > Run 'app'`. En ligne de commande : `./gradlew assembleDebug`.

Le workflow GitHub Actions compile automatiquement l'APK à chaque push sur `main`.

## Permissions requises

| Permission | Usage |
|---|---|
| `INTERNET` | Communication avec l'API DECEL |
| `POST_NOTIFICATIONS` | Afficher les notifications (Android 13+) |
| `SCHEDULE_EXACT_ALARM` | Sonnerie à l'heure exacte (Android 12+) |
| `RECEIVE_BOOT_COMPLETED` | Reprogrammer les alarmes après redémarrage |

## Structure

- `app/src/main/java/com/doumdoum/edt/ui/` — activités et fragments (auth, accueil,
  examens, cours/TD, wallet, emploi du temps)
- `app/src/main/java/com/doumdoum/edt/network/` — client API DECEL et session
- `app/src/main/java/com/doumdoum/edt/data/` — base Room (événements)
- `app/src/main/java/com/doumdoum/edt/alarm/` — alarmes exactes et notifications
