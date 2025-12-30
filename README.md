# Projet CKOALA - Aide à la classification d'observations naturelles (PPO & TM)

javac -cp ".:lib_ext/*" gui/*.java lib/*.java
java  -cp ".:lib_ext/*" gui.TypologieIHM

![Java Version](https://img.shields.io/badge/Java-17-blue)
![Pipeline Status](https://gitlab.univ-lille.fr/leo.schneider.etu/projet-ckoa-ppo/badges/main/pipeline.svg)
![Coverage](https://gitlab.univ-lille.fr/leo.schneider.etu/projet-ckoa-ppo/badges/main/coverage.svg)
![License](https://img.shields.io/badge/License-MIT-green)

---

## 1. Objectif du projet

**CKOALA** (*C'est Quoi Là ?*) est un assistant numérique intelligent permettant de classer des observations naturelles (arbres, nuages, etc.) dans une typologie hiérarchique.

L'utilisateur renseigne ce qu'il observe (forme, taille, couleur...), et l'application parcourt un arbre de décision pour proposer la catégorie la plus spécifique correspondante.

---

## 2. Architecture du Noyau Fonctionnel

Le cœur du système repose sur trois concepts clés, modélisés dans le dossier `lib/`.

### 2.1. Les Catégories ( `Categorie.java` )

Les catégories sont organisées en arborescence (ex: *Arbre > Conifère > Épicéa*).

* Chaque catégorie définit des caractéristiques attendues.
* **Héritage :** Une catégorie fille hérite des caractéristiques de sa mère.
* **Contrainte d'inclusion :** Le domaine de valeurs d'une fille doit être un **sous-ensemble strict** de celui de la mère.

### 2.2. Les Domaines de Valeurs ( `Caracteristique.java` )

Chaque caractéristique est associée à un domaine de valeurs précis :

* **Intervalle** : Une plage numérique continue.
  * *Exemple :* `taille` comprise entre `[5.0, 50.0]`.
* **Ensemble** : Une liste finie de valeurs textuelles.
  * *Exemple :* `forme` valant `{conique, arrondi, irrégulier}`.

### 2.3. Les Observations ( `Observation.java` )

Ce sont les données saisies par l'utilisateur au moment de l'exécution.

* Pour qu'une observation soit validée dans une catégorie, elle doit respecter **toutes** les contraintes de cette catégorie et de ses parents.

---

## 3. Structure du Projet

Voici l'organisation des fichiers du dépôt :

```text
.
├── Main.java                # Point d'entrée : Charge le XML et lance le questionnaire
├── lib/                     # Noyau fonctionnel (Logique métier)
│   ├── Caracteristique.java
│   ├── Categorie.java
│   ├── Observation.java
│   └── Typologie.java
├── tree/                    # Base de connaissances (Données)
│   ├── arbres.xml
│   └── nuages.xml
├── tests/                   # Tests unitaires (JUnit 5)
│   ├── TestsCaracteristique.java
│   ├── TestsCategorie.java
│   ├── TestsObservations.java
│   └── TestsTypologie.java
├── ci-dependencies/         # Outils CI téléchargés (JUnit, JaCoCo)
├── out/                     # Dossier de compilation (non versionné)
├── .gitlab-ci.yml           # Pipeline d'intégration continue
├── install_deps.sh          # Script d'installation des libs (JUnit, JaCoCo)
├── tests.sh                 # Script de lancement des tests
└── README.md                # Documentation du projet
```

---

## 4. Utilisation

Ce projet ne nécessite pas d'outils de build complexes (Maven/Gradle). Il fonctionne avec **Java 17** standard.

### 4.1. Compilation

Pour compiler le projet, utilisez la commande javac à la racine :

```bash
mkdir -p out/classes
javac -d out/classes -encoding UTF-8 Main.java lib/*.java
```

### 4.2. Exécution

Pour lancer l'application (charge tree/arbres.xml par défaut) :

```bash
java -cp out/classes Main
```

---

## 5. Intégration Continue (CI/CD)

Une pipeline GitLab CI a été mise en place pour automatiser la vérification du code à chaque commit.

| Étape             |      Job      |            Description |
| :----------------- | :-----------: | ---------------------: |
| **Build**    |  `compile`  |   Compile le code Java |
| **Test**     | `run-tests` |          Lance JUnit 5 |
| **Qualité** |  `jacoco`  | Vérifie la couverture |

Pour lancer les tests en local comme sur le serveur :

```bash
# Rendre les scripts exécutables (une seule fois)
chmod +x install_deps.sh tests.sh

# 1) Installer les dépendances utilisées par le CI (JUnit standalone, JaCoCo)
./install_deps.sh

# 2) Lancer les tests (le script compile le code et exécute JUnit)
./tests.sh
```

Remarques :

`install_deps.sh` télécharge le jar JUnit standalone dans `ci-dependencies/`
et récupère JaCoCo (utilisé sur le CI). Le script `tests.sh` s'appuie sur
`ci-dependencies/junit-platform-console-standalone.jar` pour compiler et
exécuter les tests localement.

---

## 6. Auteurs

Projet réalisé par **Anaïs BALLARD** et **Xilban MULLER** dans le cadre du module **PPO & TM** (école d'ingénieurs Polytech Lille).

## Licence

Ce projet est distribué sous la licence MIT. Voir le fichier `LICENSE` pour le texte complet.
