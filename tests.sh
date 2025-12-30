#!/bin/bash

# Script pour lancer les tests localement sur ton ordinateur

# 1. On s'assure que les outils sont là
if [ ! -d "ci-dependencies" ]; then
    echo "⚠️  Outils manquants. Lancement du script d'installation..."
    bash install_deps.sh
fi

JUNIT_JAR="ci-dependencies/junit-platform-console-standalone.jar"
BUILD_DIR="out"

# Nettoyage
rm -rf $BUILD_DIR

echo "--- 1. Compilation du Code Source ---"
mkdir -p $BUILD_DIR/classes
javac -d $BUILD_DIR/classes -encoding UTF-8 Main.java lib/*.java

# Copie des XML pour que les tests les trouvent
mkdir -p $BUILD_DIR/classes/tree
cp tree/*.xml $BUILD_DIR/classes/tree/

echo "--- 2. Compilation des Tests ---"
mkdir -p $BUILD_DIR/test-classes
# On compile les tests en leur donnant accès au code source (classes) et à JUnit (jar)
javac -d $BUILD_DIR/test-classes \
    -encoding UTF-8 \
    -cp "$BUILD_DIR/classes:$JUNIT_JAR" \
    tests/*.java

if [ $? -ne 0 ]; then
    echo "❌ Erreur de compilation des tests."
    exit 1
fi

echo "--- 3. Exécution des Tests avec JaCoCo ---"
# On lance JUnit en lui indiquant où sont les classes compilées
# JaCoCo est maintenant ACTIVÉ pour mesurer le coverage localement

JACOCO_AGENT="ci-dependencies/jacoco/lib/jacocoagent.jar"
JACOCO_CLI="ci-dependencies/jacoco/lib/jacococli.jar"

# Vérifier que JaCoCo existe
if [ ! -f "$JACOCO_AGENT" ]; then
    echo "⚠️  JaCoCo non trouvé. Lancement du script d'installation..."
    bash install_deps.sh
fi

# Exécuter les tests AVEC l'agent JaCoCo pour générer jacoco.exec
java -javaagent:$JACOCO_AGENT=destfile=$BUILD_DIR/jacoco.exec,includes=lib/*,output=file \
    -jar $JUNIT_JAR \
    --scan-classpath \
    -cp "$BUILD_DIR/classes:$BUILD_DIR/test-classes" \
    --details tree \
    --disable-banner

echo ""
echo "--- 4. Génération du Rapport JaCoCo ---"
# Générer le rapport JaCoCo en XML
# IMPORTANT: limiter le rapport aux classes du package 'lib' pour éviter
# d'inclure des classes utilitaires ou le Main en package par défaut.
mkdir -p $BUILD_DIR/coverage
# On pointe explicitement sur le répertoire contenant les classes compilées de 'lib'
java -jar $JACOCO_CLI report $BUILD_DIR/jacoco.exec \
    --classfiles $BUILD_DIR/classes/lib \
    --sourcefiles lib \
    --xml $BUILD_DIR/coverage/jacoco.xml

# Extraire et afficher le pourcentage de couverture
echo ""
echo "📊 Analyse de la couverture..."
python3 << 'PYTHON_EOF'
import xml.etree.ElementTree as ET
import sys

try:
    tree = ET.parse('out/coverage/jacoco.xml')
    root = tree.getroot()
    
    for package in root.findall('.//package'):
        if package.get('name') == 'lib':
            for counter in package.findall('counter'):
                if counter.get('type') == 'INSTRUCTION':
                    missed = int(counter.get('missed'))
                    covered = int(counter.get('covered'))
                    total = missed + covered
                    percentage = (covered / total) * 100
                    target_90 = total * 0.90
                    
                    print(f"\n✅ Couverture du Code (lib/)")
                    print(f"   Instructions: {covered}/{total} ({percentage:.1f}%)")
                    print(f"   🎯 Cible 90%: {target_90:.0f} instructions")
                    if percentage >= 90:
                        print(f"   ✨ Objectif atteint!")
                    else:
                        print(f"   📈 Écart: {target_90 - covered:.0f} instructions")
except Exception as e:
    print(f"⚠️  Impossible de lire le rapport JaCoCo: {e}")
    sys.exit(0)
PYTHON_EOF
