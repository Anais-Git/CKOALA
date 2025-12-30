#!/bin/bash

# Ce script télécharge les outils nécessaires pour tester (JUnit et JaCoCo)
# exactement comme le fait le serveur GitLab CI.

LIB_DIR="ci-dependencies"
mkdir -p $LIB_DIR

# URLs (identiques au CI pour la cohérence)
JUNIT_URL="https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.9.3/junit-platform-console-standalone-1.9.3.jar"
JACOCO_URL="https://search.maven.org/remotecontent?filepath=org/jacoco/jacoco/0.8.13/jacoco-0.8.13.zip"

echo "--- Téléchargement des dépendances ---"

# 1. Télécharger JUnit Standalone
if [ ! -f "$LIB_DIR/junit-platform-console-standalone.jar" ]; then
    echo "⬇️  Téléchargement de JUnit..."
    curl -L $JUNIT_URL -o "$LIB_DIR/junit-platform-console-standalone.jar"
else
    echo "✅ JUnit déjà présent."
fi

# 2. Télécharger et extraire JaCoCo
if [ ! -d "$LIB_DIR/jacoco" ]; then
    echo "⬇️  Téléchargement de JaCoCo..."
    curl -L $JACOCO_URL -o "$LIB_DIR/jacoco.zip"
    echo "📦 Extraction de JaCoCo..."
    unzip -q -o "$LIB_DIR/jacoco.zip" -d "$LIB_DIR/jacoco"
    rm "$LIB_DIR/jacoco.zip" # Nettoyage
else
    echo "✅ JaCoCo déjà présent."
fi

echo "--- Terminé ! Les outils sont dans le dossier '$LIB_DIR' ---"