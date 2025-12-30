package lib;

import java.util.*;

/**
 * Modélise une caractéristique et son domaine de valeurs autorisé.
 * Une caractéristique est définie par un intitulé (ex: "taille") et un type
 * (soit "ensemble" de String, soit "intervalle" de double).
 */
public class Caracteristique {
    private String intitule;
    private String type; // "ensemble" ou "intervalle"
    private List<String> elements; // Utilisé si type = "ensemble"
    private double inf, sup; // Utilisé si type = "intervalle"
    
    /**
     * Construit une nouvelle caractéristique et valide les domaines.
     * * @param intitule Le nom (ex: "ecorce").
     * @param type Le type ("ensemble" ou "intervalle").
     * @param elements La liste des valeurs si c'est un ensemble (sinon null).
     * @param inf La borne inférieure si c'est un intervalle (sinon 0).
     * @param sup La borne supérieure si c'est un intervalle (sinon 0).
     * @throws IllegalArgumentException Si le type est invalide ou si le domaine est mal formé.
     */
    public Caracteristique(String intitule, String type, List<String> elements, double inf, double sup) {
        if (type == null || (!type.equals("ensemble") && !type.equals("intervalle"))) {
            throw new IllegalArgumentException("Type invalide: " + type);
        }

        this.intitule = intitule;
        this.type = type;

        // Initialisation et validation spécifiques au type
        if ("ensemble".equals(type)) {
            if (elements == null || elements.isEmpty()) {
                throw new IllegalArgumentException("Un ensemble doit avoir des éléments");
            }
            // On crée une *nouvelle* ArrayList pour s'assurer qu'elle est mutable
            // (nécessaire pour la méthode merge())
            this.elements = new ArrayList<>(elements); 
            this.inf = 0; 
            this.sup = 0;
        } 
        else if ("intervalle".equals(type)) {
            if (inf > sup || Double.isNaN(inf) || Double.isNaN(sup)) {
                throw new IllegalArgumentException("L'intervalle [" + inf + ", " + sup + "] est invalide");
            }
            this.elements = null; 
            this.inf = inf;
            this.sup = sup;
        }
    }
    
    /**
     * Fusionne une autre caractéristique dans celle-ci.
     * C'est utilisé pour construire la liste des questions dans Typologie.
     * Si 'aiguilles' = [brosse] et qu'on merge 'aiguilles' = [peigne],
     * on obtient 'aiguilles' = [brosse, peigne].
     * * @param otherCarac La caractéristique à fusionner (généralement d'une autre catégorie).
     */
    public void merge(Caracteristique otherCarac) {
        // On ne fusionne que si les intitulés et les types sont identiques.
        if (!this.intitule.equals(otherCarac.getIntitule()) || !this.type.equals(otherCarac.getType())) {
            return; 
        }

        if ("ensemble".equals(this.type)) {
            // Fait l'union des deux ensembles (sans doublons)
            if (otherCarac.getElements() != null) {
                for (String elem : otherCarac.getElements()) {
                    if (!this.elements.contains(elem)) {
                        this.elements.add(elem);
                    }
                }
            }
        } else if ("intervalle".equals(this.type)) {
            // Fait l'union des deux intervalles (le min des inf, le max des sup)
            this.inf = Math.min(this.inf, otherCarac.getInf());
            this.sup = Math.max(this.sup, otherCarac.getSup());
        }
    }
    
    /**
     * Vérifie si la valeur (Object) fournie par l'utilisateur est valide
     * pour le domaine de *cette* caractéristique.
     * * @param valeur La valeur observée (un String ou un Double).
     * @return true si la valeur est compatible, false sinon.
     */
    public boolean valeurValide(Object valeur) {
        if ("ensemble".equals(type)) {
            
            // Logique "ET" (Multi-valeurs) pour les ensembles
            String userValue = valeur.toString().trim();
            if (userValue.isEmpty()) {
                return false; // Une entrée vide ne valide rien
            }

            // 1. On sépare l'entrée utilisateur par la virgule (ex: "dentelee, ovale")
            String[] userItems = userValue.split(",\\s*"); 
            
            // 2. On vérifie que *CHAQUE* item saisi est valide
            for (String item : userItems) {
                String trimmedItem = item.trim(); 
                if (trimmedItem.isEmpty()) continue; // Gère les cas comme "a,,b"

                boolean itemFound = false;
                int optionIndex = 0;
                
                // 3. On cherche une correspondance laxiste (startsWith)
                // (ex: "fissure" valide "fissuree")
                while (!itemFound && optionIndex < this.elements.size()) {
                    String option = this.elements.get(optionIndex);
                    if (option.startsWith(trimmedItem)) { 
                        itemFound = true; // Arrête la boucle while interne
                    }
                    optionIndex++;
                }
                
                // Si un seul des items n'est pas trouvé, la validation échoue
                if (!itemFound) {
                    return false; 
                }
            }
            
            // Si on arrive ici, c'est que tous les items ont été trouvés
            return true; 
            
        } else if ("intervalle".equals(type)) {
            // Logique simple pour les intervalles
            if (valeur instanceof Number) {
                double val = ((Number)valeur).doubleValue();
                return val >= inf && val <= sup;
            }
            return false;
        }
        throw new IllegalStateException("Type inconnu: " + type);
    }
    
    /**
     * Vérifie si cette caractéristique (la "fille") est un sous-ensemble
     * compatible de l'autre (la "mère").
     * C'est la validation de la "contrainte d'inclusion" du sujet.
     * * @param autre La caractéristique de la catégorie Mère.
     * @return true si la fille est incluse (ou égale) à la mère.
     */
    public boolean estSousEnsembleDe(Caracteristique autre) {
        if (!this.intitule.equals(autre.intitule)) return false;
        
        if ("ensemble".equals(this.type) && "ensemble".equals(autre.type)) {
            // L'ensemble de la mère (autre) doit contenir tous les éléments de la fille (this)
            return autre.elements.containsAll(this.elements);
        } else if ("intervalle".equals(this.type) && "intervalle".equals(autre.type)) {
            // L'intervalle de la fille (this) doit être inclus dans celui de la mère (autre)
            return this.inf >= autre.inf && this.sup <= autre.sup;
        }
        return false; // Types incompatibles (ex: un ensemble et un intervalle)
    }

    // --- Getters standards ---
    
    public String getIntitule() { return intitule; }
    public String getType() { return type; }
    public List<String> getElements() { return elements != null ? Collections.unmodifiableList(elements) : null; }
    public double getInf() { return inf; }
    public double getSup() { return sup; }

}