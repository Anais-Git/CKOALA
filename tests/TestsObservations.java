package tests;

import lib.Observation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;

public class TestsObservations {
    
    @Test
    void testAjoutEtRecuperation() {
        // Test basique du stockage
        Observation obs = new Observation(new HashMap<>());
        
        obs.ajouterValeur("taille", 10.0);
        obs.ajouterValeur("forme", "conique");
        
        // On vérifie qu'on retrouve bien nos petits
        assertTrue(obs.contientCaracteristique("taille"));
        assertEquals(10.0, obs.getValeur("taille"));
        assertEquals("conique", obs.getValeur("forme"));
        
        // On s'assure qu'on invente pas des trucs
        assertFalse(obs.contientCaracteristique("truc_inexistant"));
    }
}