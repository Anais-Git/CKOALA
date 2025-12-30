package tests;

import lib.Categorie;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;

public class TestsCategorie {
    
    @Test
    void testHierarchieEtProfondeur() {
        // On se monte une petite hiérarchie à la main pour tester la récursivité
        // TOP -> N1 -> N2
        Categorie racine = new Categorie("TOP", null, new ArrayList<>());
        Categorie niveau1 = new Categorie("N1", racine, new ArrayList<>());
        Categorie niveau2 = new Categorie("N2", niveau1, new ArrayList<>());

        // Vérif des niveaux, attention TOP est à 0
        assertEquals(0, racine.getDepth(), "Racine mal calée");
        assertEquals(1, niveau1.getDepth());
        assertEquals(2, niveau2.getDepth(), "La profondeur déconne au niveau 2");
        
        // Vérif rapide des liens parents
        assertEquals(racine, niveau1.getMere());
    }
}