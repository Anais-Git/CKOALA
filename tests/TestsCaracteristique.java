package tests;

import lib.Caracteristique;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TestsCaracteristique {

    @Test
    void testConstructeurIntervalle() {
        // On check si les bornes min/max sont bien enregistrées
        Caracteristique c = new Caracteristique("taille", "intervalle", null, 0.0, 10.0);
        assertEquals(0.0, c.getInf());
        assertEquals(10.0, c.getSup());
        // Juste pour être sûr que le nom suit
        assertEquals("taille", c.getIntitule());
    }

    @Test
    void testValeurValideMultiEtUnmodifiable() {
        Caracteristique c = new Caracteristique("prop", "ensemble", Arrays.asList("a", "b"), 0, 0);

        // multi valeurs séparées par une virgule
        assertTrue(c.valeurValide("a, b"));
        // entrée avec double virgule (élément vide ignoré)
        assertTrue(c.valeurValide("a,,b"));
        // valeur non présente
        assertFalse(c.valeurValide("c"));

        // getElements retourne une liste non modifiable
        List<String> elements = c.getElements();
        assertThrows(UnsupportedOperationException.class, () -> {
            elements.add("z");
        });
    }

    @Test
    void testMergeEnsembleNoDuplicate() {
        Caracteristique c1 = new Caracteristique("f", "ensemble", Arrays.asList("a", "b"), 0, 0);
        Caracteristique c2 = new Caracteristique("f", "ensemble", Arrays.asList("b", "c"), 0, 0);
        c1.merge(c2);
        List<String> merged = c1.getElements();
        assertEquals(3, merged.size());
        assertTrue(merged.containsAll(Arrays.asList("a", "b", "c")));
    }

    @Test
    void testEstSousEnsembleIntituleDifferent() {
        Caracteristique a = new Caracteristique("x", "ensemble", Arrays.asList("a"), 0, 0);
        Caracteristique b = new Caracteristique("y", "ensemble", Arrays.asList("a"), 0, 0);
        assertFalse(a.estSousEnsembleDe(b));
    }

    @Test
    void testConstructeurEnsemble() {
        // Cas classique : une liste de strings définie
        List<String> vals = Arrays.asList("a", "b");
        Caracteristique c = new Caracteristique("forme", "ensemble", vals, 0, 0);
        
        // Faut que les éléments y soient
        assertTrue(c.getElements().contains("a"));
        assertTrue(c.getElements().contains("b"));
    }

    @Test
    void testValeurValideIntervalle() {
        Caracteristique c = new Caracteristique("taille", "intervalle", null, 5.0, 10.0);
        
        // Tests aux limites et au milieu, ça doit passer
        assertTrue(c.valeurValide(7.5), "7.5 est bien entre 5 et 10");
        assertTrue(c.valeurValide(5.0), "La borne inf est incluse");
        assertTrue(c.valeurValide(10.0), "La borne sup est incluse aussi");
        
        // Là on teste si ça rejette bien ce qui dépasse
        assertFalse(c.valeurValide(4.9), "4.9 c'est non");
        assertFalse(c.valeurValide(10.1), "10.1 c'est non aussi");
    }

    @Test
    void testValeurValideEnsembleMatchLaxiste() {
        // On vérifie la petite feature "startsWith" qu'on a codé
        Caracteristique c = new Caracteristique("couleur", "ensemble", Arrays.asList("rouge", "bleu"), 0, 0);
        
        assertTrue(c.valeurValide("rouge"), "Le mot exact doit passer");
        assertTrue(c.valeurValide("rou"), "Le début du mot doit passer (mode flemme utilisateur)");
        
        assertFalse(c.valeurValide("vert"), "Si c'est pas dans la liste, on jette");
    }

    @Test
    void testMergeEnsemble() {
        // Scenario : on fusionne les questions de deux arbres différents
        Caracteristique c1 = new Caracteristique("f", "ensemble", Arrays.asList("a"), 0, 0);
        Caracteristique c2 = new Caracteristique("f", "ensemble", Arrays.asList("b"), 0, 0);
        
        c1.merge(c2);
        
        // À la fin, c1 doit avoir tout le monde
        assertTrue(c1.getElements().contains("a"));
        assertTrue(c1.getElements().contains("b"), "Le merge a raté, 'b' n'est pas là");
    }

    @Test
    void testMergeIntervalle() {
        // Mère : taille [5.0, 50.0]
        Caracteristique c1 = new Caracteristique("taille", "intervalle", null, 5.0, 50.0);
        
        // Autre : taille [10.0, 60.0]
        Caracteristique c2 = new Caracteristique("taille", "intervalle", null, 10.0, 60.0);
        
        c1.merge(c2);
        
        // Le résultat doit être l'union : [min(5.0, 10.0), max(50.0, 60.0)] = [5.0, 60.0]
        assertEquals(5.0, c1.getInf(), "Le borne inférieure après fusion doit être le minimum.");
        assertEquals(60.0, c1.getSup(), "La borne supérieure après fusion doit être le maximum.");
    }
    
    @Test
    void testValeurValideIntervalleTypeInvalide() {
        // Teste si une String est refusée pour un intervalle
        Caracteristique c = new Caracteristique("taille", "intervalle", null, 5.0, 10.0);
        
        assertFalse(c.valeurValide("sept"), "Une chaîne de caractères ne doit pas valider un intervalle.");
    }

    @Test
    void testEstSousEnsembleIntervalle() {
        // Mère : taille [0.0, 50.0]
        Caracteristique mere = new Caracteristique("taille", "intervalle", null, 0.0, 50.0);
        
        // Fille 1 : taille [5.0, 45.0] -> Doit être inclus (PASS)
        Caracteristique filleIncluse = new Caracteristique("taille", "intervalle", null, 5.0, 45.0);
        assertTrue(filleIncluse.estSousEnsembleDe(mere), "Intervalle [5, 45] doit être inclus dans [0, 50]");

        // Fille 2 : taille [0.0, 50.0] -> Doit être inclus (Égalité acceptée) (PASS)
        Caracteristique filleEgale = new Caracteristique("taille", "intervalle", null, 0.0, 50.0);
        assertTrue(filleEgale.estSousEnsembleDe(mere), "L'égalité des domaines doit être acceptée");
        
        // Fille 3 : taille [-1.0, 45.0] -> Non inclus (FAIL: déborde la borne inf)
        Caracteristique filleNonIncluseInf = new Caracteristique("taille", "intervalle", null, -1.0, 45.0);
        assertFalse(filleNonIncluseInf.estSousEnsembleDe(mere), "Doit rejeter si la borne inf est trop basse");

        // Fille 4 : taille [5.0, 55.0] -> Non inclus (FAIL: déborde la borne sup)
        Caracteristique filleNonIncluseSup = new Caracteristique("taille", "intervalle", null, 5.0, 55.0);
        assertFalse(filleNonIncluseSup.estSousEnsembleDe(mere), "Doit rejeter si la borne sup est trop haute");
    }

    @Test
    void testEstSousEnsembleEnsemble() {
        // Mère : ecorce {lisse, fissuree, plaques}
        List<String> mereElements = Arrays.asList("lisse", "fissuree", "plaques");
        Caracteristique mere = new Caracteristique("ecorce", "ensemble", mereElements, 0, 0);
        
        // Fille 1 : ecorce {fissuree, plaques} -> Doit être inclus (PASS)
        List<String> filleIncluseElements = Arrays.asList("fissuree", "plaques");
        Caracteristique filleIncluse = new Caracteristique("ecorce", "ensemble", filleIncluseElements, 0, 0);
        assertTrue(filleIncluse.estSousEnsembleDe(mere), "L'ensemble de la fille doit être inclus dans celui de la mère");
        
        // Fille 2 : ecorce {lisse, fissuree, plaques, ecailles} -> Non inclus (FAIL: 'ecailles' manque chez la mère)
        List<String> filleNonIncluseElements = Arrays.asList("lisse", "fissuree", "plaques", "ecailles");
        Caracteristique filleNonIncluse = new Caracteristique("ecorce", "ensemble", filleNonIncluseElements, 0, 0);
        assertFalse(filleNonIncluse.estSousEnsembleDe(mere), "Doit rejeter si la fille a des éléments que la mère n'a pas");
        
        // Fille 3 : Types différents -> Non inclus (FAIL)
        Caracteristique filleIncompatible = new Caracteristique("ecorce", "intervalle", null, 0.0, 10.0);
        assertFalse(filleIncompatible.estSousEnsembleDe(mere), "Doit rejeter si les types sont différents (ensemble vs intervalle)");
    }

    @Test
    void testConstructeurExceptions() {
        // Couverture : ligne 30 (type null ou inconnu)
        assertThrows(IllegalArgumentException.class, () -> {
            new Caracteristique("t", "inconnu", null, 0.0, 0.0);
        }, "Doit rejeter un type de caractéristique non supporté.");

        // Couverture : ligne 30 (type null)
        assertThrows(IllegalArgumentException.class, () -> {
            new Caracteristique("t", null, null, 0.0, 0.0);
        }, "Doit rejeter un type null.");

        // Couverture : ligne 35 (ensemble sans éléments)
        assertThrows(IllegalArgumentException.class, () -> {
            new Caracteristique("t", "ensemble", new ArrayList<>(), 0.0, 0.0);
        }, "Doit rejeter un ensemble vide.");
        
        // Couverture : ligne 44 (intervalle invalide: NaN)
        assertThrows(IllegalArgumentException.class, () -> {
            new Caracteristique("t", "intervalle", null, Double.NaN, 5.0);
        }, "Doit rejeter une borne invalide (NaN).");
    }
    
    @Test
    void testMergeNegatif() {
        // Couverture : ligne 56 (fusion impossible)
        Caracteristique c1 = new Caracteristique("taille", "intervalle", null, 5.0, 10.0);
        
        // Cas 1: Intitulé différent (doit retourner sans fusionner)
        Caracteristique c2 = new Caracteristique("forme", "intervalle", null, 0.0, 5.0);
        c1.merge(c2);
        assertEquals(5.0, c1.getInf(), "Ne doit pas fusionner si l'intitulé est différent.");
        
        // Cas 2: Type différent (doit retourner sans fusionner)
        Caracteristique c3 = new Caracteristique("taille", "ensemble", Arrays.asList("a"), 0, 0);
        c1.merge(c3);
        assertEquals(5.0, c1.getInf(), "Ne doit pas fusionner si le type est différent.");
    }
    
    @Test
    void testValeurValideExceptions() {
        // Couverture : ligne 107 (type inconnu: type non valide)
        // (test volontairement laissé vide : la construction valide empêche les types inconnus)
        
        // Force le type à une valeur non prévue par le code (simule une corruption mémoire)
        // ATTENTION: Nécessite d'accéder à la variable 'type' par un setter ou la réflexion pour un test pur
        // Pour la simplicité et la couverture: ce test est souvent considéré optionnel car cette erreur est censée être bloquée par le constructeur.
    }
    
    
}

// Tests ajoutés depuis AdditionalTests.java
// (fusionnés ici car ils ciblent directement la classe Caracteristique)

// Test constructeur intervalle avec inf > sup
@SuppressWarnings("unused")
class ExtraCaracteristiqueTests {
    @org.junit.jupiter.api.Test
    void testConstructeurIntervalleInfSupInvalide() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Caracteristique("t", "intervalle", null, 10.0, 5.0);
        });
    }

    @org.junit.jupiter.api.Test
    void testValeurValideEnsembleVideRetourneFalse() {
        Caracteristique c = new Caracteristique("couleur", "ensemble", java.util.Arrays.asList("rouge", "bleu"), 0, 0);
        assertFalse(c.valeurValide("   "), "Une entrée vide ne doit pas être considérée valide");
    }
}