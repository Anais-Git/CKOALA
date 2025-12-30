import java.util.HashMap;
import java.util.Map;
import lib.*; // Assurez-vous d'importer toutes les classes lib

public class Main {
    public static void main(String[] args) {
        
        Typologie typologie = null;
        
        try {
            typologie = new Typologie("tree/arbres.xml"); 
            
            if (typologie != null) {
                // Créer l'Observation avec toutes les valeurs désirées
                Map<String, Object> obsData = new HashMap<>();
                

                // 2. Simuler une observation simple qui correspond à un feuillu
                obsData.put("forme", "arrondi, irregulier, conique"); 
                obsData.put("taille du tronc", 1); 
                obsData.put("taille", 10); 
                obsData.put("ecorce", "ecailles, fissuree, plaque, lisse"); 
                obsData.put("feuilles", "dentelee, lobe, ovale"); 
                
                Observation obs = new Observation(obsData);
                
                // Lancer la classification SANS Scanner
                typologie.lancerClassificationSimulee(obs);
            }
            
        } catch (Exception e) {
            // ... (Gestion de l'exception) ...
            System.err.println(e.getMessage());
            e.printStackTrace();
        }
    }
}