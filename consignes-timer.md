# Repit, timer de sport Android : consignes

## Objectif

* Application Android native avec une seule fonction : alterner effort et repos pendant un nombre de répétitions choisi.
* Trois réglages : effort, repos, répétitions.
* Deux écrans : Réglage (`Setup`) et Séance (`Workout`).
* Priorités, dans l'ordre : fiabilité écran éteint, lisibilité à deux mètres, Live Update, sobriété.
* Aucune permission internet, aucun compte, aucune télémétrie.
* Application en anglais. Traductions ajoutées plus tard.
* Nom : `Repit`. Package : `fr.armand.repit`. Dépôt : https://github.com/devarmiche/repit.git
* Licence : GPL-3.0-or-later. Fichier `LICENSE` complet et en-tête `SPDX-License-Identifier: GPL-3.0-or-later` dans chaque fichier source.
* Toute dépendance doit être libre et compatible avec la GPLv3.

## Technique

* Projet neuf, sans fork. Un seul module Gradle.
* Kotlin, Jetpack Compose, Material 3, coroutines et `StateFlow`.
* DataStore pour mémoriser les trois derniers réglages. Pas de base de données.
* `minSdk` 26. `compileSdk` et `targetSdk` : dernière version stable.
* `androidx.core` 1.17.0 ou plus, pour les Live Updates.
* Versions stables uniquement, dans `libs.versions.toml`.
* Pas de framework d'injection ni de bibliothèque de navigation.
* Vérifier les API récentes dans la documentation officielle avant de les utiliser.

## Règles de code

* Noms de variables explicites, même longs.
* Lettre seule réservée à `i`, `n`, `x`, `y`, `z` dans leur usage mathématique ou d'itération.
* Pas de gestion d'erreur défensive non demandée.
* Pas de commentaire qui paraphrase le code.
* Pas de fonctionnalité absente de ce document.
* Le moins de fichiers et d'abstractions possible.

## Langue

* Tout est en anglais : code, noms, ressources, commentaires, tests, commits, `README.md`.
* Anglais par défaut dans `res/values/strings.xml`. Ne créer aucune traduction.
* Aucun texte visible en dur dans le code, notification et libellés d'accessibilité compris.
* Phrases complètes avec paramètres positionnels (`%1$d`). Ne jamais assembler des fragments.
* `plurals` pour tout texte accordé à un nombre.
* Attribut `translatable="false"` pour les textes à ne pas traduire.
* Commentaire de contexte dans `strings.xml` pour les textes ambigus, comme « Work » ou « Rest ».
* Durées et nombres formatés selon la langue du système.
* `generateLocaleConfig` activé, pour le choix de langue par application.
* Mise en page tolérante à des textes 40 % plus longs. Marges `start` et `end`, jamais `left` et `right`.

## Déroulé d'une séance

* Préparation de 5 s, fixe.
* Puis effort et repos en alternance.
* Pas de repos après le dernier effort.
* Durée totale : effort x répétitions + repos x (répétitions - 1). La préparation n'est pas comptée.
* Si le repos vaut 0, les efforts s'enchaînent.

## Moteur

* Kotlin pur, sans dépendance Android. L'horloge est injectée.
* Source de vérité : l'échéance de la phase en cours, sur `SystemClock.elapsedRealtime()`.
* Le temps restant se calcule depuis l'échéance. Ne jamais décrémenter un compteur.
* L'échéance suivante part de l'échéance précédente. Aucune dérive cumulée.
* Après un réveil tardif, rattraper les phases expirées. Ne jouer que le dernier signal.
* Actions : démarrer, pause, reprendre, phase précédente, phase suivante, arrêter.
* Un changement de phase manuel ouvre la phase voisine avec sa durée entière. Il joue le signal de changement. En pause, il reste en pause et silencieux.
* Sans effet avant la préparation et après le dernier effort.
* Affichage arrondi à la seconde supérieure.

## Service

* Service de premier plan, démarré et arrêté avec la séance.
* Le service possède le moteur. L'interface observe son état et envoie des actions.
* Type : `specialUse`, avec la propriété de justification dans le manifeste. Vérifier les exigences actuelles.
* `WakeLock` partiel pendant une phase active. Le libérer en pause et à l'arrêt.
* La séance continue si l'activité est détruite.
* Demander `POST_NOTIFICATIONS` au premier démarrage. En cas de refus, la séance démarre quand même.

## Notification et Live Update

Documentation : https://developer.android.com/develop/ui/views/notifications/live-update

Conditions de promotion :

* Permission `android.permission.POST_PROMOTED_NOTIFICATIONS` dans le manifeste.
* `setRequestPromotedOngoing(true)` et `setOngoing(true)`.
* `contentTitle` renseigné.
* Style `NotificationCompat.ProgressStyle`.
* Aucun `RemoteViews`, pas de `setColorized(true)`, pas de résumé de groupe.
* Canal silencieux, d'importance supérieure à `IMPORTANCE_MIN`.

Contenu :

* Titre : « Work 3 of 8 ».
* Texte : « Next: rest 10 s ».
* Un segment par phase, proportionnel à sa durée, coloré selon son type. Au-delà de 20 phases, un segment par répétition.
* Compte à rebours natif avec `setWhen`, `setUsesChronometer(true)` et `setChronometerCountDown(true)`. `setWhen` attend une heure murale : convertir l'échéance.
* En pause : pas de chronomètre, `setShortCriticalText` affiche « Paused ».
* Deux actions : « Pause » ou « Resume », « Stop ».
* Un appui ouvre la séance.

Mise à jour :

* Ne pas republier chaque seconde. Le système anime le compte à rebours.
* Republier à chaque changement de phase et à chaque action. Entre-temps, au plus toutes les 5 s pour la progression.
* Sous Android 16, la même notification reste une notification classique avec ses actions.

## Signaux

* Bip court à 3, 2 et 1 s de la fin d'une phase. Bip long au changement. Signal distinct à la fin.
* Vibration à chaque changement de phase.
* Bips générés par le projet, sans fichier audio tiers.
* Focus audio `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`. Le rendre après chaque signal.
* Pas d'écran de préférences. Le volume suit celui du téléphone.

## Design

* Style Material très épuré. Un seul élément dominant par écran.
* Pas de dégradé, pas d'ombre, pas d'illustration, pas d'emoji.
* Police : Roboto Flex embarquée. Chiffres tabulaires pour tous les temps.
* Affichage edge-to-edge, avec respect des marges système.

Couleurs : celles de Material You, tirées du fond d'écran. Pas de palette fixe. Avant Android 12, les couleurs Material 3 par défaut.

* Effort : `primary` et `onPrimary`.
* Repos : `secondaryContainer` et `onSecondaryContainer`.
* Neutre et préparation : `surfaceContainerHigh` et `onSurface`.
* Fond de l'application : `background`. Texte secondaire : `onSurfaceVariant`.
* Thèmes clair et sombre selon le système.
* Seule l'icône de l'application garde une couleur propre. Elle suit le fond d'écran si les icônes thématisées sont activées.

Écran Réglage (accueil) :

* Trois blocs empilés, coins de 32 dp : « Work » (effort), « Rest » (repos), « Rounds » (neutre).
* Dans chaque bloc : le libellé, une grande valeur, deux boutons de 60 dp, moins et plus.
* Pas de 5 s pour les durées, de 1 pour les répétitions. Répétition accélérée par appui long.
* Un appui sur la valeur permet de la saisir au clavier.
* Limites : effort de 5 s à 60 min, repos de 0 à 60 min, répétitions de 1 à 99.
* Valeurs au premier lancement : 40 s, 20 s, 8. Ensuite, les derniers réglages utilisés.
* Durée totale calculée en direct, libellé « Total ».
* Bouton « Start » de 80 dp de haut, sur toute la largeur.

Écran Séance :

* Le fond entier prend la couleur de la phase. Transition de 300 ms.
* Au centre : nom de la phase (« Get ready », « Work », « Rest »), temps restant, « 3 of 8 ».
* De part et d'autre de « 3 of 8 » : deux boutons à icône de 60 dp, phase précédente et phase suivante. Désactivés s'il n'y a pas de phase voisine.
* Le temps occupe la largeur disponible, environ 230 sp pour deux chiffres. La taille s'adapte à `1:30`.
* En dessous : barre des phases et temps total restant.
* En bas : deux boutons de 96 dp de haut. « Pause » ou « Resume » (large) et « Stop ».
* « Stop » demande une confirmation. La séance continue pendant la question. Dans la notification, « Stop » arrête sans confirmation.
* L'écran reste allumé tant que cette vue est visible.
* À la fin : « Done », puis retour au réglage par un bouton.

Accessibilité :

* Libellé pour chaque bouton à icône.
* Annonce TalkBack à chaque changement de phase, pas à chaque seconde.
* Mise en page correcte avec la pseudo-langue `en-XA`.
* Mise en page correcte avec une police système à 200 % et en paysage.

## Tests

Principes :

* Tester le comportement observable, pas l'implémentation.
* Le moteur s'écrit en TDD : test en échec, code minimal, nettoyage.
* Chaque bug corrigé reçoit d'abord un test qui le reproduit.
* Un test vérifie un seul comportement. Structure : given, when, then.
* Noms en anglais, sous forme de phrase : `resuming after a long pause keeps the remaining time`. Dans `androidTest`, utiliser le camelCase.
* Doublures écrites à la main (`FakeClock`, `FakeSignalPlayer`). Pas de bibliothèque de mocks.
* Aucun `Thread.sleep`, aucune attente réelle, aucune dépendance à l'heure, au fuseau ou à l'ordre d'exécution.
* Ne jamais désactiver, supprimer ou assouplir un test pour le faire passer. Si un test est faux, expliquer pourquoi dans le commit.

Outils :

* JUnit 4 et `kotlinx-coroutines-test` pour les tests unitaires.
* Robolectric pour le service et la notification.
* Compose UI Test pour les écrans.
* Kover pour la couverture.

Tests unitaires du moteur :

* 8 répétitions de 20 s et 10 s : 3:50 exactement, hors préparation.
* Séquence exacte des phases et des signaux pour 2 répétitions.
* Repos à 0 : les efforts s'enchaînent.
* Une seule répétition : aucun repos.
* Limites : effort de 5 s et de 60 min, 99 répétitions.
* Arrondi du temps affiché, à la milliseconde près autour d'un changement de seconde.
* Pause longue puis reprise. Pauses répétées. Pause pendant la préparation.
* Réveils irréguliers sur 99 répétitions : aucune dérive.
* Réveil tardif qui saute plusieurs phases : phase correcte, un seul signal.
* Réveil après la fin prévue : séance terminée.
* Phase précédente et suivante : durée entière, signal unique, pause conservée, aucun effet aux extrémités.
* Actions répétées ou hors contexte : pause en pause, reprise en marche, arrêt après la fin. Aucun effet.

Tests Robolectric :

* Titre, texte et actions de la notification pour chaque état : préparation, effort, repos, pause.
* Promotion demandée, notification permanente, segments conformes aux phases.
* Chronomètre présent en marche et absent en pause. Heure de fin correcte.
* Aucune republication chaque seconde.
* Les actions de la notification pilotent le moteur.
* `WakeLock` pris en marche, libéré en pause, à l'arrêt et à la fin.
* Service arrêté à la fin de la séance.
* Derniers réglages relus après redémarrage.

Tests d'interface :

* Boutons plus et moins, limites et saisie au clavier.
* Total mis à jour après chaque réglage.
* « Start » ouvre la séance avec les bonnes valeurs.
* « Pause » devient « Resume ». « Stop », une fois confirmé, ramène au réglage.
* Rotation pendant une séance : l'état est conservé.
* Chaque bouton à icône a un libellé d'accessibilité.
* Rechercher les éléments par texte de ressource ou libellé. `testTag` en dernier recours.

Couverture :

* Moteur : 95 % des branches au minimum, seuil vérifié par le build.
* Reste du projet : pas de seuil. Ne pas écrire de test sans valeur pour gonfler un chiffre.

## Standards de développement

Architecture :

* Flux unidirectionnel : l'état descend, les actions remontent.
* État d'interface immuable, exposé en `StateFlow`, collecté avec `collectAsStateWithLifecycle`.
* Composables sans état quand c'est possible, avec un `@Preview` par état principal.
* Aucune logique métier dans les composables ni dans le service.
* Dispatchers et horloge injectés par constructeur. Pas de `GlobalScope`.
* Interface créée seulement si elle a deux implémentations réelles, doublure de test comprise.

Qualité statique :

* ktlint via Spotless pour le formatage. Style officiel Kotlin, configuré dans `.editorconfig`.
* detekt pour l'analyse, avec la configuration par défaut. Toute règle désactivée est justifiée dans le fichier de configuration.
* `allWarningsAsErrors` pour Kotlin et `warningsAsErrors` pour Android Lint.
* Exclure des erreurs les alertes de nouvelle version de dépendance. Elles casseraient le build sans changement de code.
* Aucun `@Suppress` ni fichier `baseline` sans justification écrite.
* Pas de code mort, pas de `TODO`, pas de `!!`.

Build :

* Gradle Wrapper versionné. Versions exactes dans `libs.versions.toml`, sans plage dynamique.
* Build `release` avec R8 et réduction des ressources. L'application `release` doit démarrer.
* Aucun secret ni clé de signature dans le dépôt.
* Chaque dépendance ajoutée est justifiée dans le message de commit.

Git :

* Commits petits et cohérents, au format Conventional Commits : `feat:`, `fix:`, `test:`, `refactor:`, `build:`, `docs:`.
* Chaque commit compile et passe les tests.
* `.gitignore` adapté à Android.

Intégration continue :

* Workflow GitHub Actions dans `.github/workflows/ci.yml`, sur push et pull request.
* Il exécute la commande de contrôle ci-dessous, avec cache Gradle et JDK identique au projet.
* Permissions du workflow en lecture seule.

Documentation :

* `README.md` : présentation, prérequis, compilation, tests, architecture en quelques lignes.
* `CLAUDE.md` : commandes utiles et règles de ce document à respecter lors des prochaines sessions. 60 lignes au maximum.

## Étapes

Une étape est terminée quand la commande de contrôle passe et que ses tests existent. Faire alors un ou plusieurs commits locaux. Ne rien pousser.

1. Projet, outils de qualité, intégration continue et thème.
2. Moteur, en TDD.
3. Écran Réglage et mémorisation des réglages.
4. Service, signaux et écran Séance.
5. Notification et Live Update.
6. Thème sombre, accessibilité, paysage et documentation.

Commande de contrôle :

```
./gradlew spotlessCheck detekt lint test koverVerify assembleDebug assembleRelease
```

* Sous PowerShell, utiliser `.\gradlew.bat`.
* Lancer aussi `connectedDebugAndroidTest` si un appareil ou un émulateur est connecté.

## Vérifications sur appareil

Sur appareil ou émulateur Android 16 QPR1 ou plus :

* Séance de 10 minutes écran éteint, avec un écart final inférieur à 200 ms. Mesurer avec les journaux horodatés du build `debug`.
* Pastille dans la barre d'état et carte sur l'écran verrouillé.
* Promotion confirmée par `adb shell dumpsys notification --noredact`.
* Actions fonctionnelles sans ouvrir l'application.
* Musique atténuée pendant un signal, puis rétablie.
* En `en-XA`, tous les textes visibles sont accentués, notification comprise. Un texte non accentué est écrit en dur.

L'écran éteint se vérifie sur un vrai téléphone. Un émulateur ne reproduit pas la mise en veille.

Sans appareil disponible, lister les vérifications restantes. Ne pas les déclarer faites.

## Hors périmètre

* Traductions.
* Séances enregistrées, modèles, EMOM, effort sans durée, ajout de temps.
* Voix, widget, tuile, historique, statistiques, Wear OS, Health Connect.

## Conduite

* En cas d'ambiguïté, choisir l'option la plus simple.
* Avant de terminer, relire tout le diff comme un relecteur exigeant et corriger les défauts trouvés.
* Donner le résultat réel de la commande de contrôle, échecs compris.
* À la fin, résumer ce qui fonctionne, ce qui n'a pas été vérifié et les choix faits.
