package lib;

import java.util.*;

/**
 * Représente une catégorie (un nœud) dans la hiérarchie de la typologie.
 * Cette version ne stocke que le lien vers la mère (parent),
 * elle ne connaît pas ses enfants directs.
 */
public class Categorie {
    private String nom;
    private Categorie mere;
    private List<Caracteristique> caracteristiques;
    
    /**
     * Construit une nouvelle catégorie.
     * @param nom Le nom de la catégorie (ex: "conifere").
     * @param mere La catégorie parente (ou null pour "TOP").
     * @param caracteristiques La liste des caractéristiques (initialisée vide).
     */
    public Categorie(String nom, Categorie mere, List<Caracteristique> caracteristiques) {
        this.nom = nom;
        this.mere = mere;
        this.caracteristiques = new ArrayList<>();
        
        // On n'a plus besoin de s'ajouter à la liste d'enfants de la mère
    }
    
    /**
     * Ajoute une caractéristique à la liste de cette catégorie.
     * @param carac La caractéristique à ajouter.
     */
    public void ajouterCaracteristique(Caracteristique carac) {
        this.caracteristiques.add(carac);
    }
    
    /**
     * Calcule la profondeur de la catégorie dans l'arbre (distance à la racine).
     * Utilisé pour trouver la catégorie la plus spécifique lors de la classification.
     * (TOP = 0, arbre = 1, conifere = 2, ...)
     * @return La profondeur (int)
     */
    public int getDepth() {
        if (mere == null) {
            return 0; // Cas de la racine "TOP"
        }
        // Appel récursif pour remonter la hiérarchie
        return 1 + mere.getDepth();
    }
    
    // --- Getters standards ---

    public String getNom() { return nom; }
    public Categorie getMere() { return mere; }
    public List<Caracteristique> getCaracteristiques() { return caracteristiques; }
}