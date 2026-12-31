# FitBandTracker

Application Android native de suivi nutritionnel, sportif et d'hydratation intelligente, synchronisée avec la montre connectée **Band 10 Pro** via **Android Health Connect** et **Bluetooth Low Energy (BLE)**.

---

## Fonctionnalités

### Tableau de bord & Analyse
* **Balance calorique dynamique :** Suivi en temps réel des calories consommées vs calories brûlées (métabolisme de base + activité), avec vue **Budget hebdomadaire** (lissage sur 7 jours).
* **Score de récupération matinal :** Indicateur de forme calculé à partir de la fréquence cardiaque au repos (FCR) et du sommeil.
* **Graphiques de tendance :** Visualisation de l'évolution sur 7 et 30 jours.

### Nutrition
* **Journal alimentaire :** Suivi par repas (Petit-déjeuner, Déjeuner, Dîner, Collations) avec répartition des macronutriments (Protéines, Glucides, Lipides).
* **Saisie rapide :** Recherche d'aliments via l'API **Open Food Facts**, scan de code-barres (CameraX + ML Kit), bouton *« Cloner le repas d'hier »* et recettes favorites.

### Sport & Montre Band 10 Pro
* **Synchronisation Health Connect :** Importation automatique des calories actives/totales, fréquence cardiaque, pas, sommeil et exercices depuis l'application compagnon de la montre.
* **Fréquence cardiaque en direct (BLE) :** Lecture temps réel pendant l'effort via le profil standard *Heart Rate Service* (`0x180D`).
* **Surcharge progressive :** Historique des charges et répétitions de la séance précédente affiché automatiquement en musculation.

### Hydratation & Rappels intelligents
* **Objectif adaptatif :** L'objectif d'eau journalier augmente automatiquement après chaque séance de sport synchronisée.
* **Notifications interactives :** Rappels périodiques (avec heures calmes la nuit) intégrant des boutons d'action directe (`+250 ml`, `+500 ml`) sans ouvrir l'application, plus un rappel bonus 15 minutes après une séance.

### Ergonomie & Export
* **Widgets Android (Jetpack Glance) :** Affichage rapide des calories restantes, ajout d'eau en un clic et accès direct au scanner depuis l'écran d'accueil.
* **Export de données :** Génération de bilans mensuels au format CSV / PDF.

---

## Stack technique

* **Langage :** Kotlin (100%) — Min SDK 26 (Android 8.0) / Target SDK 35
* **Interface :** Jetpack Compose (Material Design 3, thèmes clair/sombre) & Jetpack Glance
* **Architecture :** MVVM + Clean Architecture
* **Base de données & Tâches de fond :** Room Database, WorkManager, Coroutines & StateFlow
* **Réseau & Injection :** Retrofit, Kotlinx Serialization, Hilt
* **Capteurs & APIs :** Android Health Connect, BLE, CameraX + ML Kit, Open Food Facts
* **CI/CD :** GitHub Actions (compilation automatique de l'APK)

---

## Installation de l'APK via GitHub Actions

Ce dépôt utilise **GitHub Actions** pour compiler automatiquement l'application dans le cloud à chaque modification sur la branche `main`.

1. Rendez-vous dans l'onglet **Actions** de ce dépôt GitHub.
2. Cliquez sur le dernier workflow réussi (**Build Android APK** avec une coche verte).
3. En bas de la page, dans la section **Artifacts**, téléchargez **FitBandTracker-debug-apk**.
4. Décompressez le fichier `.zip` sur votre téléphone Android et ouvrez `app-debug.apk` pour l'installer *(autorisez l'installation depuis des sources inconnues si demandé)*.

---

## Configuration de la Band 10 Pro

1. Installez **Health Connect** sur votre téléphone (intégré par défaut dès Android 14).
2. Ouvrez l'application officielle de votre **Band 10 Pro** et activez la synchronisation avec **Health Connect** dans les paramètres.
3. Lancez **FitBandTracker** et accordez les permissions demandées (Health Connect, Notifications, Caméra et Bluetooth).
