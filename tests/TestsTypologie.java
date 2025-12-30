package tests;

import lib.Typologie;
import lib.Observation;
import lib.Categorie;
import lib.Caracteristique;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.io.File;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.PrintStream;
import java.io.InputStream;
import java.util.Scanner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TestsTypologie {
    
    private static final String VALID_XML_PATH = "tree/arbres.xml";

    // --- Test 1: Chargement initial ---
    @Test
    void testChargementFichierXML() {
        File f = new File(VALID_XML_PATH);
        
        if (f.exists()) {
            // Utilise assertDoesNotThrow pour s'assurer que le constructeur NE LÈVE PAS d'exception (pour un fichier valide)
            assertDoesNotThrow(() -> { 
                new Typologie(VALID_XML_PATH);
            }, "Le chargement a planté pour le fichier de test standard.");
        } else {
            System.err.println("Warning : '" + VALID_XML_PATH + "' introuvable, on skip ce test.");
        }
    }

    // --- Test 2: Classification réussie vers la catégorie la plus spécifique (epicea) ---
    @Test
    void testClassificationReussieEtSpecificite() throws Exception { 
        File f = new File(VALID_XML_PATH);
        
        if (!f.exists()) {
            System.err.println("Warning : '" + VALID_XML_PATH + "' introuvable, classification skip.");
            return;
        }

        // 1. Charger la typologie
        Typologie typologie = new Typologie(VALID_XML_PATH);
        
        // Catégories nécessaires pour l'assertion (maintenant réelles)
        Categorie catMere = typologie.getCategorie("conifere");
        Categorie catFille = typologie.getCategorie("epicea"); 

        // Double vérification, même si on sait qu'elles existent maintenant
        assertNotNull(catMere, "Catégorie 'conifere' non trouvée.");
        assertNotNull(catFille, "Catégorie 'epicea' non trouvée.");

        // 2. Créer une observation qui match SPECIFIQUEMENT 'epicea' (Depth 3)
        Map<String, Object> valeurs = new HashMap<>();
        
        // Contraintes ARBRE (1), CONIFERE (2), EPICEA (3)
        valeurs.put("forme", "conique"); 
        valeurs.put("taille du tronc", 1.0); // Dans [0.5, 1.5]
        valeurs.put("taille", 25.0); // Dans [20.0, 30.0]
        valeurs.put("ecorce", "ecailles"); 
        valeurs.put("aiguilles", "brosse"); // Caractéristique propre à epicea
        
        Observation obs = new Observation(valeurs);
        
        // 3. Classer l'observation
        List<Categorie> resultats = typologie.classer(obs);

        // 4. Assertions
        assertFalse(resultats.isEmpty(), "Le classement ne doit pas être vide.");
        assertEquals(1, resultats.size(), "Il doit y avoir un seul résultat le plus spécifique.");
        
        // Le résultat doit être la catégorie la plus spécifique ("epicea")
        assertEquals(catFille.getNom(), resultats.get(0).getNom(), "Le résultat doit être la catégorie la plus profonde ('epicea').");
        
        // Vérifier que la profondeur est bien la maximale (3)
        assertEquals(3, resultats.get(0).getDepth(), "La profondeur doit être 3.");
    }
    
    // --- Test 3: Classification incomplète ---
    @Test
    void testClassificationObservationIncomplete() throws Exception { 
        File f = new File(VALID_XML_PATH);
        if (!f.exists()) return;
        
        Typologie typologie = new Typologie(VALID_XML_PATH);
        Categorie catArbre = typologie.getCategorie("arbre");
        assertNotNull(catArbre, "Catégorie 'arbre' non trouvée.");
        
        // Observation incomplète : Manque "taille du tronc" (obligatoire pour 'arbre')
        Map<String, Object> valeurs = new HashMap<>();
        valeurs.put("forme", "conique"); 
        valeurs.put("taille", 25.0); 

        Observation obs = new Observation(valeurs);
        List<Categorie> resultats = typologie.classer(obs);

        // Puisque 'taille du tronc' est requis pour la catégorie ARBRE (Depth 1), 
        // le classement doit échouer et retourner une liste vide.
        assertTrue(resultats.isEmpty(), "Le classement doit être vide si l'observation est incomplète.");
    }

    // --- Test 4: Robustesse de l'inclusion invalide ---
    @Test
    void testRobustesseInclusionInvalide() {
        // XML qui crée une contrainte incohérente (fille a un domaine plus large que la mère)
        String xmlInvalide = """
            <typologie>
                <categorie><nom>TOP</nom><mere>TOP</mere></categorie>
                <categorie>
                    <nom>mere</nom><mere>TOP</mere>
                    <caracteristique><intitule>taille</intitule><intervalle><inf>5.0</inf><sup/>50.0</intervalle></caracteristique>
                </categorie>
                <categorie>
                    <nom>fille_invalide</nom><mere>mere</mere>
                    <caracteristique>
                        <intitule>taille</intitule><intervalle><inf>1.0</inf><sup/>40.0</intervalle>
                    </caracteristique>
                </categorie>
            </typologie>
            """;
        
        Path tempFilePath = null; 
        
        try {
            tempFilePath = Files.createTempFile("invalid_typology", ".xml");
            Files.writeString(tempFilePath, xmlInvalide);
            final String finalPath = tempFilePath.toString();

            // On s'attend à ce que le constructeur lève une Exception
            assertThrows(Exception.class, () -> { 
                new Typologie(finalPath);
            }, "Le chargement d'une typologie incohérente doit lever une Exception.");

        } catch (IOException e) {
            fail("Erreur I/O lors de la création du fichier temporaire: " + e.getMessage());
        } finally {
            if (tempFilePath != null) {
                try {
                    Files.deleteIfExists(tempFilePath);
                } catch (IOException e) {
                    System.err.println("Impossible de supprimer le fichier temporaire: " + e.getMessage());
                }
            }
        }
    }

    @Test
    void testGettersTypologie() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>child1</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>child2</nom>
                    <mere>TOP</mere>
                </categorie>
            </typologie>
            """;
        Path temp = Files.createTempFile("getter_test", ".xml");
        Files.writeString(temp, xml);

        try {
            Typologie t = new Typologie(temp.toString());
            
            // Test getCategories
            List<Categorie> categories = t.getCategories();
            assertNotNull(categories, "Les catégories ne doivent pas être null");
            assertTrue(categories.size() >= 2, "Devrait avoir au moins 2 catégories");
            
            // Test getCategorie
            Categorie top = t.getCategorie("TOP");
            assertNotNull(top, "TOP devrait exister");
            assertEquals("TOP", top.getNom(), "Le nom doit être TOP");
            
            // Test getEnfantsDe
            List<Categorie> enfants = t.getEnfantsDe(top);
            assertNotNull(enfants, "Les enfants ne doivent pas être null");
            assertTrue(enfants.size() >= 2, "TOP devrait avoir au moins 2 enfants");
            
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testTypologieQuestionsFusionneesEtClasser() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>cat1</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>prop1</intitule>
                        <ensemble>
                            <element>a</element>
                            <element>b</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
                <categorie>
                    <nom>cat2</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>prop1</intitule>
                        <ensemble>
                            <element>a</element>
                            <element>c</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
            </typologie>
            """;
        Path temp = Files.createTempFile("fusion_test", ".xml");
        Files.writeString(temp, xml);

        try {
            Typologie t = new Typologie(temp.toString());
            
            // Test getQuestionsFusionnees
            Map<String, Caracteristique> questions = t.getQuestionsFusionnees();
            assertNotNull(questions, "Les questions ne doivent pas être null");
            assertTrue(questions.containsKey("prop1"), "La question 'prop1' doit exister");
            
            // Vérifier que 'prop1' contient l'union des ensembles {a, b, c}
            Caracteristique prop1Fusionnee = questions.get("prop1");
            assertEquals("ensemble", prop1Fusionnee.getType(), "Le type doit être 'ensemble'");
            assertTrue(prop1Fusionnee.getElements().size() >= 3, "Devrait avoir a, b, c après fusion");
            
            // Test classer avec une observation
            Observation obs = new Observation(new HashMap<>());
            obs.ajouterValeur("prop1", "a");
            List<Categorie> resultats = t.classer(obs);
            assertNotNull(resultats, "Les résultats ne doivent pas être null");
            
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testPrintDescendantsAndPrintTypologie() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>parent</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>color</intitule>
                        <ensemble>
                            <element>red</element>
                            <element>blue</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
                <categorie>
                    <nom>child1</nom>
                    <mere>parent</mere>
                    <caracteristique>
                        <intitule>size</intitule>
                        <intervalle>
                            <inf>0.0</inf>
                            <sup>100.0</sup>
                        </intervalle>
                    </caracteristique>
                </categorie>
                <categorie>
                    <nom>child2</nom>
                    <mere>parent</mere>
                </categorie>
            </typologie>
            """;
        Path temp = Files.createTempFile("print_test", ".xml");
        Files.writeString(temp, xml);

        try {
            Typologie t = new Typologie(temp.toString());

            // Test printTypologie
            ByteArrayOutputStream baos1 = new ByteArrayOutputStream();
            PrintStream oldOut = System.out;
            System.setOut(new PrintStream(baos1));
            try {
                t.printTypologie();
            } finally {
                System.setOut(oldOut);
            }
            String output1 = baos1.toString();
            assertTrue(output1.contains("Typologie:") && output1.contains("parent") && output1.contains("Caractéristique:"),
                "printTypologie should display the typology structure");

            // Test printDescendants
            ByteArrayOutputStream baos2 = new ByteArrayOutputStream();
            System.setOut(new PrintStream(baos2));
            try {
                Categorie parentCat = t.getCategorie("parent");
                t.printDescendants(parentCat, "");
            } finally {
                System.setOut(oldOut);
            }
            String output2 = baos2.toString();
            assertTrue(output2.contains("child1") || output2.contains("child2"),
                "printDescendants should display descendants");

        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testLancerClassificationInteractive() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>simple</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>prop</intitule>
                        <ensemble>
                            <element>a</element>
                            <element>b</element>
                        </ensemble>
                    </caracteristique>
                    <caracteristique>
                        <intitule>size</intitule>
                        <intervalle>
                            <inf>0.0</inf>
                            <sup>100.0</sup>
                        </intervalle>
                    </caracteristique>
                </categorie>
            </typologie>
            """;

        Path temp = Files.createTempFile("interactive_test", ".xml");
        Files.writeString(temp, xml);

        try {
            Typologie t = new Typologie(temp.toString());

            // Tester executerClassificationAvecScanner avec un Scanner mockié
            String userInput = "a\n50.5\n";
            java.io.ByteArrayInputStream mockInput = new java.io.ByteArrayInputStream(userInput.getBytes());
            Scanner mockScanner = new Scanner(mockInput);

            // Capturer la sortie console
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream oldOut = System.out;
            System.setOut(new PrintStream(baos));

            try {
                List<Categorie> results = t.executerClassificationAvecScanner(mockScanner);
                assertNotNull(results, "Les résultats de classification ne doivent pas être null");
                // Nous attendons que 'simple' soit retourné
                assertTrue(results.stream().anyMatch(c -> "simple".equals(c.getNom())),
                    "La classification devrait trouver la catégorie 'simple'");
            } finally {
                System.setOut(oldOut);
                mockScanner.close();
            }

            String output = baos.toString();
            assertTrue(output.contains("Début de la classification interactive") &&
                       output.contains("Résultat de la classification"),
                "La sortie doit contenir les traces de classification");

        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testExecuterClassificationAvecScannerNombreInvalideUtiliseZero() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>numcat</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>size</intitule>
                        <intervalle>
                            <inf>0.0</inf>
                            <sup>10.0</sup>
                        </intervalle>
                    </caracteristique>
                </categorie>
            </typologie>
            """;

        Path temp = Files.createTempFile("interactive_nf", ".xml");
        Files.writeString(temp, xml);
        try {
            Typologie t = new Typologie(temp.toString());

            // On fournit une entrée invalide pour l'intervalle
            String userInput = "not_a_number\n"; // pour la question size
            java.io.ByteArrayInputStream mockInput = new java.io.ByteArrayInputStream(userInput.getBytes());
            Scanner mockScanner = new Scanner(mockInput);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream oldOut = System.out;
            System.setOut(new PrintStream(baos));
            try {
                List<Categorie> res = t.executerClassificationAvecScanner(mockScanner);
                // Comme la valeur sera remplacée par 0.0 et 0.0 est dans l'intervalle [0,10],
                // la catégorie 'numcat' doit être retournée
                assertNotNull(res);
                assertTrue(res.stream().anyMatch(c -> "numcat".equals(c.getNom())));
            } finally {
                System.setOut(oldOut);
                mockScanner.close();
            }

            String output = baos.toString();
            assertTrue(output.contains("entrée invalide") || output.contains("0.0"), "Doit afficher un message d'erreur et utiliser 0.0");

        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testGetQuestionsFusionneesFusionIntervalle() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>c1</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>taille</intitule>
                        <intervalle>
                            <inf>1.0</inf>
                            <sup>5.0</sup>
                        </intervalle>
                    </caracteristique>
                </categorie>
                <categorie>
                    <nom>c2</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>taille</intitule>
                        <intervalle>
                            <inf>3.0</inf>
                            <sup>10.0</sup>
                        </intervalle>
                    </caracteristique>
                </categorie>
            </typologie>
            """;

        Path temp = Files.createTempFile("fusion_intervalle", ".xml");
        Files.writeString(temp, xml);
        try {
            Typologie t = new Typologie(temp.toString());
            var questions = t.getQuestionsFusionnees();
            assertTrue(questions.containsKey("taille"));
            var taille = questions.get("taille");
            // Après fusion on doit avoir l'union: inf = min(1.0,3.0)=1.0 sup = max(5.0,10.0)=10.0
            assertEquals(1.0, taille.getInf(), 1e-9);
            assertEquals(10.0, taille.getSup(), 1e-9);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // Tests ajoutés depuis AdditionalTests.java (fusionnés ici car ils ciblent Typologie)

    @Test
    void testTypologieFichierIntrouvableLanceException() {
        String fakePath = "non_existent_file_hopefully.xml";
        assertThrows(Exception.class, () -> {
            new Typologie(fakePath);
        });
    }

    @Test
    void testClasserRetournePlusieursResultatsMemeProfondeur() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>a</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>prop</intitule>
                        <ensemble>
                            <element>x</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
                <categorie>
                    <nom>b</nom>
                    <mere>TOP</mere>
                    <caracteristique>
                        <intitule>prop</intitule>
                        <ensemble>
                            <element>x</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
            </typologie>
            """;

        Path temp = Files.createTempFile("multi_match", ".xml");
        Files.writeString(temp, xml);
        try {
            Typologie t = new Typologie(temp.toString());
            Observation obs = new Observation(new HashMap<>());
            obs.ajouterValeur("prop", "x");
            List<Categorie> results = t.classer(obs);
            assertEquals(2, results.size(), "Deux catégories au même niveau doivent être retournées");
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    void testLancerClassificationSimuleeAfficheEtRetourne() throws Exception {
        String xml = """
            <typologie>
                <categorie>
                    <nom>TOP</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>parent</nom>
                    <mere>TOP</mere>
                </categorie>
                <categorie>
                    <nom>child</nom>
                    <mere>parent</mere>
                    <caracteristique>
                        <intitule>p</intitule>
                        <ensemble>
                            <element>v</element>
                        </ensemble>
                    </caracteristique>
                </categorie>
            </typologie>
            """;

        Path temp = Files.createTempFile("simulee", ".xml");
        Files.writeString(temp, xml);
        try {
            Typologie t = new Typologie(temp.toString());
            java.util.Map<String,Object> map = new HashMap<>();
            map.put("p", "v");
            Observation obs = new Observation(map);

            List<Categorie> res = t.lancerClassificationSimulee(obs);
            assertNotNull(res);
            assertEquals(1, res.size());
            assertEquals("child", res.get(0).getNom());
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}