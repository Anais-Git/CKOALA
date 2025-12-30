package lib;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.DocumentBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.w3c.dom.Element;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.stream.Collectors;
import org.xml.sax.SAXException;
import java.io.IOException;


/**
 * Classe principale qui gère la typologie.
 * Elle est responsable du chargement du fichier XML, de la validation
 * de la hiérarchie, et de l'orchestration du processus de classification.
 * Elle expose l'API nécessaire pour l'interface graphique (IHM).
 */
public class Typologie {
    
    /** Le nom de la typologie (défini par la première catégorie du XML). */
    private String nom;
    
    /** La liste de *toutes* les catégories, y compris "TOP". C'est notre "source de vérité". */
    private List<Categorie> categories; // Rendre privée pour une meilleure encapsulation

    /**
     * Construit la typologie en parsant le fichier XML.
     * C'est ici que la hiérarchie est construite et validée.
     * @param file Le chemin vers le fichier XML (ex: "tree/arbres.xml").
     * @throws Exception Si la typologie est incohérente (contrainte d'inclusion non respectée).
     */
    public Typologie(String file) throws Exception { // SIGNATURE MODIFIÉE
        
        Document doc;
        
        try {
            // Configuration standard du parseur DOM
            File xmlFile = new File(file);
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            
            // Le parsing lui-même peut lever des checked exceptions (IOException, SAXException)
            doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize(); // Nettoyage du XML
            
        } catch (Exception e) {
            // Si le fichier est illisible ou mal formé (parsing XML), on propage l'erreur
            throw new Exception("Erreur de parsing ou d'accès au fichier XML: " + e.getMessage(), e);
        }
        
        // Initialisation de la liste avec la catégorie racine "TOP"
        this.categories = new ArrayList<>();
        Categorie root = new Categorie("TOP", null, null);
        this.categories.add(root);
        this.nom = root.getNom(); 

        // Récupération de toutes les balises <categorie>
        NodeList categories = doc.getElementsByTagName("categorie"); 

        for (int i = 0; i < categories.getLength(); i++) {
            Element cat = (Element) categories.item(i);
            
            // Parsing des infos de base
            String nom = cat.getElementsByTagName("nom").item(0).getTextContent();
            String mere = cat.getElementsByTagName("mere").item(0).getTextContent();
            
            if (i == 0) {
                this.nom = nom;
            }

            // On retrouve l'objet Categorie de la mère (par son nom)
            final String mereNom = mere; 
            Categorie catMere = this.categories.stream()
                .filter(c -> c.getNom().equals(mereNom))
                .findFirst()
                .orElse(null); 

            // On crée la nouvelle catégorie et on la lie à sa mère
            Categorie nouvelleCategorie = new Categorie(nom, catMere, null);

            // Parsing des caractéristiques
            NodeList caracs = cat.getElementsByTagName("caracteristique");
            List<Caracteristique> listCarac = new ArrayList<>(); // Liste temporaire

            for (int j = 0; j < caracs.getLength(); j++) {
                Element carac = (Element) caracs.item(j);
                String intitule = carac.getElementsByTagName("intitule").item(0).getTextContent();
                
                // Détection du type (ensemble ou intervalle)
                String type = "";
                if (carac.getElementsByTagName("ensemble").getLength() > 0) {
                        type = "ensemble";
                    } else {
                        type = "intervalle";
                    }

                Caracteristique car = null;

                // Cas 1: C'est un ensemble
                if (carac.getElementsByTagName("ensemble").getLength() > 0) {
                    NodeList elements = carac.getElementsByTagName("element");
                    List<String> listElements = new ArrayList<>();
                    for (int k = 0; k < elements.getLength(); k++) {
                        listElements.add(elements.item(k).getTextContent());
                        }
                    car = new Caracteristique(intitule, type, listElements, 0, 0);
                }
                
                // Cas 2: C'est un intervalle
                if (carac.getElementsByTagName("intervalle").getLength() > 0) {
                    double inf = Double.parseDouble(carac.getElementsByTagName("inf").item(0).getTextContent());
                    double sup = Double.parseDouble(carac.getElementsByTagName("sup").item(0).getTextContent());
                    car = new Caracteristique(intitule, type, null, inf, sup);
                }
                listCarac.add(car);
            }

            // Ajout des caractéristiques parsées à l'objet Categorie
            for (Caracteristique c : listCarac) {
                if (c != null) { 
                    nouvelleCategorie.ajouterCaracteristique(c);
                }
            }
            
            // On ajoute la catégorie finalisée à notre liste globale
            this.categories.add(nouvelleCategorie);
            
            // VÉRIFICATION DE L'INCLUSION (Contrainte du sujet)
            if (catMere != null && !"TOP".equals(catMere.getNom())) {
                
                for (Caracteristique caracFille : nouvelleCategorie.getCaracteristiques()) {
                    
                    // ...on cherche la caractéristique correspondante chez la mère
                    Caracteristique caracMereCorrespondante = null;
                    int k = 0;
                    while (caracMereCorrespondante == null && k < catMere.getCaracteristiques().size()) {
                        Caracteristique caracMere = catMere.getCaracteristiques().get(k);
                        if (caracMere.getIntitule().equals(caracFille.getIntitule())) {
                            caracMereCorrespondante = caracMere;
                        }
                        k++;
                    }

                    // *** Le bloc de débogage est retiré pour la version finale ***


                    // Si la mère a cette caractéristique (c'est un héritage)
                    if (caracMereCorrespondante != null) {
                        // On vérifie si le domaine de la fille est inclus dans celui de la mère
                        if (!caracFille.estSousEnsembleDe(caracMereCorrespondante)) {
                            // Si non, le XML est incohérent, on lève une erreur.
                            throw new Exception("Erreur de typologie: La catégorie '" + nouvelleCategorie.getNom() +
                                "' ne respecte pas l'inclusion compatible pour '" + caracFille.getIntitule() +
                                "' héritée de '" + catMere.getNom() + "'.");
                        }
                    }
                }
            }
        } // Fin de la boucle for(i)
    } // Fin du constructeur
    
    // ---------------------------
    //  API PUBLIQUE POUR L'IHM 
    // ---------------------------
    public Map<String, Caracteristique> getQuestionsFusionnees() {
        // On utilise un LinkedHashMap pour garder l'ordre des questions (meilleur pour l'IHM)
        Map<String, Caracteristique> questions = new LinkedHashMap<>();
        
        for (Categorie cat : this.categories) {
            if ("TOP".equals(cat.getNom())) continue; 
            
            for (Caracteristique newCarac : cat.getCaracteristiques()) {
                String intitule = newCarac.getIntitule();
                
                if (!questions.containsKey(intitule)) {
                    // On CLONE la caractéristique pour éviter de modifier l'originale de la catégorie
                    Caracteristique clonedCarac = new Caracteristique(
                        newCarac.getIntitule(), 
                        newCarac.getType(), 
                        newCarac.getElements(), // Le constructeur de Caracteristique gère la copie de la liste
                        newCarac.getInf(), 
                        newCarac.getSup()
                    );
                    questions.put(intitule, clonedCarac);
                } else {
                    // La clé existe, on fusionne les domaines
                    Caracteristique existingCarac = questions.get(intitule);
                    existingCarac.merge(newCarac); // Appel de la méthode de fusion
                }
            }
        }
        return questions;
    }

    /**
     * Extrait du sujet : Lance le processus de classification pure.
     * Prend l'objet Observations rempli par l'IHM et retourne les catégories les plus spécifiques.
     * * @param observation Les observations saisies par l'utilisateur.
     * @return Une liste des catégories les plus spécifiques correspondantes.
     */
    public List<Categorie> classer(Observation observation) {
        List<Categorie> matches = new ArrayList<>();
        
        // 1. Trouver toutes les catégories correspondantes (matches)
        for (Categorie cat : this.categories) {
            if ("TOP".equals(cat.getNom())) continue; 

            boolean isMatch = true;
            List<Caracteristique> caracsDeCategorie = cat.getCaracteristiques();
            
            // La catégorie est invalide si l'utilisateur n'a pas renseigné une
            // caractéristique obligatoire, OU si la valeur renseignée est invalide.
            for (Caracteristique caracCat : caracsDeCategorie) {
                 Object userValue = observation.getValeur(caracCat.getIntitule());

                if (userValue == null || !caracCat.valeurValide(userValue)) {
                    isMatch = false; 
                    break; // Stoppe la boucle interne
                }
            }
            
            if (isMatch) {
                matches.add(cat);
            }
        }
        
        // 2. Filtrer pour ne garder que la catégorie la plus spécifique (profondeur maximale)
        if (matches.isEmpty()) {
            return Collections.emptyList(); // Retourne une liste vide
        }

        // On cherche la profondeur maximale
        int maxDepth = matches.stream()
            .mapToInt(Categorie::getDepth)
            .max()
            .orElse(0); 

        // On filtre la liste pour ne garder que les catégories les plus profondes
        final int finalMaxDepth = maxDepth; 
        List<Categorie> specificMatches = matches.stream()
            .filter(cat -> cat.getDepth() == finalMaxDepth)
            .collect(Collectors.toList());
            
        return specificMatches;
    }
    
    // ---------------------------------------------------------------------------------
    //  METHODES UTILITAIRES PUBLIQUES / DÉBOGAGE
    // ---------------------------------------------------------------------------------
    
    /**
     * Permet à l'IHM d'accéder à la liste complète des catégories pour la visualisation.
     * @return Une liste immuable des catégories (y compris TOP).
     */
    public List<Categorie> getCategories() {
        return Collections.unmodifiableList(this.categories);
    }

    /**
     * Recherche une catégorie par son nom (utilisé dans le constructeur et potentiellement par l'IHM).
     * @param nom Le nom de la catégorie à trouver.
     * @return La catégorie trouvée, ou null si elle n'existe pas.
     */
    public Categorie getCategorie(String nom) {
        return this.categories.stream()
            .filter(cat -> cat.getNom().equals(nom)) 
            .findFirst()                             
            .orElse(null);                           
    }
    
    /**
     * Trouve tous les enfants directs d'une catégorie mère donnée (utilisé par l'IHM pour Graphstream).
     *
     * @param mere La catégorie parente.
     * @return Une liste contenant les catégories enfants directes.
     */
    public List<Categorie> getEnfantsDe(Categorie mere) {
        List<Categorie> enfants = new ArrayList<>();
        // On parcourt la liste *complète* des catégories
        for (Categorie cat : this.categories) {
            // Si la mère de la catégorie 'cat' est la catégorie 'mere' recherchée...
            if (cat.getMere() == mere) {
                // ... on l'ajoute à la liste des enfants.
                enfants.add(cat);
            }
        }
        return enfants;
    }
    
    /**
     * Affiche l'intégralité de la typologie (sauf TOP) dans la console.
     * Utile pour le débogage.
     */
    public void printTypologie() {
        System.out.println("Typologie: " + nom);
        for (Categorie cat : categories) {
            if ("TOP".equals(cat.getNom())) {
                continue; 
            }
            System.out.println("Catégorie: " + cat.getNom());
            if (cat.getMere() != null && !"TOP".equals(cat.getMere().getNom())) {
                System.out.println("  Mère: " + cat.getMere().getNom());
            }
            for (Caracteristique carac : cat.getCaracteristiques()) {
                System.out.println("  Caractéristique: " + carac.getIntitule() + " (" + carac.getType() + ")");
                if (carac.getType().equals("ensemble")) {
                    System.out.println("    Éléments: " + carac.getElements());
                } else if (carac.getType().equals("intervalle")) {
                    System.out.println("    Intervalle: [" + carac.getInf() + ", " + carac.getSup() + "]");
                }
            }
        }
    }


    /**
     * Affiche récursivement les descendants d'une catégorie sous forme d'arbre ASCII.
     * C'est une méthode privée (helper) pour 'lancerClassificationInteractive'.
     * @param categorie La catégorie parente dont on veut afficher les enfants.
     * @param prefix Le préfixe d'indentation (géré récursivement).
     */
    public void printDescendants(Categorie categorie, String prefix) {
        // On trouve les enfants en utilisant la méthode publique de la Typologie
        List<Categorie> enfants = getEnfantsDe(categorie); 

        for (int i = 0; i < enfants.size(); i++) {
            Categorie enfant = enfants.get(i);
            boolean estDernier = (i == enfants.size() - 1); // Pour savoir quel connecteur dessiner

            String connecteur;
            String prefixSuivant;
            
            if (estDernier) {
                connecteur = "   \\-> "; // Forme "L" pour le dernier enfant
                prefixSuivant = prefix + "       "; // Le préfixe suivant n'a pas de barre verticale
            } else {
                connecteur = "   |-> "; // Forme "T" pour les autres enfants
                prefixSuivant = prefix + "   |   "; // Le préfixe suivant continue la barre verticale
            }

            System.out.println(prefix + connecteur + enfant.getNom());
            
            // Appel récursif pour les enfants de cet enfant
            printDescendants(enfant, prefixSuivant);
        }
    }

    /**
     * Lance la classification en utilisant un objet Observation pré-rempli.
     * Cette méthode remplace l'ancien système interactif (executerClassificationAvecScanner).
     * Elle conserve l'affichage structuré et l'appel à la logique d'indulgence
     * via this.classer().
     * @param observations L'objet Observation à classer (doit être créé et rempli dans Main).
     * @return La liste des catégories les plus spécifiques trouvées.
     */
    public List<Categorie> lancerClassificationSimulee(Observation observations) {
        
        // 1. Affichage de l'entrée (pour la simulation)
        System.out.println("--- Début de la classification simulée ---");
        // FIX D'ENCAPSULATION APPLIQUÉ : Utiliser le getter public
        System.out.println("Observations fournies : " + observations.getValeurs().toString()); 
        
        // --- 2. Utiliser l'API pour classer et obtenir les résultats ---
        // Cette fonction 'classer' utilise les autres classes et la logique d'indulgence
        List<Categorie> specificMatches = this.classer(observations);

        // --- 3. Afficher le meilleur résultat ---
        System.out.println("\n--- Résultat de la classification ---");
        if (specificMatches.isEmpty()) {
            System.out.println("Aucune catégorie ne correspond parfaitement à vos observations.");
        } else {
            System.out.println("La ou les catégories les plus spécifiques correspondant à vos observations sont :");
            
            // Affichage des catégories trouvées
            for (Categorie cat : specificMatches) {
                System.out.println("-> " + cat.getNom());
            }

            // Optionnel: Affichage de l'arbre descendant (réutilise printDescendants)
            if (specificMatches.size() == 1) {
                System.out.println("\nArborescence des descendants de cette catégorie :");
                printDescendants(specificMatches.get(0), "");
            }
        }
        
        return specificMatches;
    }

     /**
     * Lance le processus de classification interactif via la console.
     * Cette fonction utilise l'API publique (getQuestionsFusionnees et classer) 
     * et sert uniquement à tester le noyau fonctionnel.
     */
    /**
     * Exécute la classification interactive en lisant depuis un Scanner.
     * Cette méthode est publique pour permettre le testing avec injection de Scanner.
     * @param scanner Le Scanner à utiliser pour lire les entrées utilisateur
     * @return La liste des catégories classifiées
     */
    public List<Categorie> executerClassificationAvecScanner(Scanner scanner) {
        Observation observations = new Observation(new HashMap<>());

        // --- 1. Utiliser l'API pour récupérer les questions ---
        System.out.println("--- Début de la classification interactive ---");
        System.out.println("Veuillez répondre aux questions suivantes :");
        
        // La Map<Intitulé, Caracteristique fusionnée> est récupérée via l'API
        Map<String, Caracteristique> questions = this.getQuestionsFusionnees(); 

        // --- 2. Poser les questions à l'utilisateur ---
        for (Caracteristique carac : questions.values()) {
            System.out.println("\nQuelle est votre observation pour \"" + carac.getIntitule() + "\" ?");
            
            if ("ensemble".equals(carac.getType())) {
                // Pour les ensembles, on affiche les options fusionnées
                System.out.print("Options possibles: " + carac.getElements() + "\nVotre choix -> ");
                String valeur = scanner.nextLine();
                observations.ajouterValeur(carac.getIntitule(), valeur);
            } 
            else if ("intervalle".equals(carac.getType())) {
                // Pour les intervalles, on donne les bornes fusionnées
                System.out.print("Entrez une valeur numérique (entre " + carac.getInf() + " et " + carac.getSup() + ") -> ");
                try {
                    String valStr = scanner.nextLine(); 
                    // Gestion de la virgule pour la France
                    valStr = valStr.replace(',', '.'); 
                    double valeur = Double.parseDouble(valStr); 
                    observations.ajouterValeur(carac.getIntitule(), valeur);
                } catch (NumberFormatException e) { 
                    System.out.println("Erreur : entrée invalide. 0.0 sera utilisé.");
                    observations.ajouterValeur(carac.getIntitule(), 0.0);
                }
            }
        }

        // --- 3. Utiliser l'API pour classer et obtenir les résultats ---
        List<Categorie> specificMatches = this.classer(observations);

        // --- 4. Afficher le meilleur résultat ---
        System.out.println("\n--- Résultat de la classification ---");
        if (specificMatches.isEmpty()) {
            System.out.println("Aucune catégorie ne correspond parfaitement à vos observations.");
        } else {
            System.out.println("La ou les catégories les plus spécifiques correspondant à vos observations sont :");
            
            // Affichage des catégories trouvées
            for (Categorie cat : specificMatches) {
                System.out.println("-> " + cat.getNom());
            }

            // Optionnel: Affichage de l'arbre descendant (réutilise printDescendants)
            if (specificMatches.size() == 1) {
                System.out.println("\nArborescence des descendants de cette catégorie :");
                printDescendants(specificMatches.get(0), "");
            }
        }

        return specificMatches;
    }

    /**
     * Lance la classification interactive en utilisant System.in comme source d'entrée.
     * Cette méthode n'est pas testable directement mais elle encapsule l'I/O système
     * en délégant à executerClassificationAvecScanner().
     */
    public void lancerClassificationInteractive() {
        Scanner scanner = new Scanner(System.in);
        try {
            executerClassificationAvecScanner(scanner);
        } finally {
            scanner.close(); 
        }
    }
    

}