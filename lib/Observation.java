package lib;
import java.util.*;

/**
 * Classe de données simple (POJO) pour stocker les observations
 * saisies par l'utilisateur.
 * Elle fonctionne comme une simple enveloppe autour d'une Map.
 */
public class Observation {
    
    /**
     * Stocke les observations sous forme de paires Clé/Valeur.
     * Clé = Intitulé de la caractéristique (ex: "taille")
     * Valeur = Objet de la valeur (ex: 25.0 ou "conique")
     */
    private Map<String, Object> valeurs;

    /**
     * Constructeur pour initialiser la map des observations.
     * @param valeurs Une map (généralement vide) à utiliser pour le stockage.
     */
    public Observation(Map<String, Object> valeurs) {
        this.valeurs = valeurs;
    }

    /**
     * Ajoute ou met à jour la valeur pour une caractéristique donnée.
     * @param caracteristique L'intitulé de la caractéristique (ex: "forme").
     * @param valeur La valeur observée (ex: "arrondi").
     */
    public void ajouterValeur(String caracteristique, Object valeur) {
        this.valeurs.put(caracteristique, valeur);
    }

    /**
     * Récupère la valeur observée pour une caractéristique.
     * @param caracteristique L'intitulé de la caractéristique.
     * @return La valeur (Object), ou null si non présente.
     */
    public Object getValeur(String caracteristique) {
        return this.valeurs.get(caracteristique);
    }

    /**
     * Vérifie si une observation a été enregistrée pour cette caractéristique.
     * @param caracteristique L'intitulé de la caractéristique.
     * @return true si une valeur est présente, false sinon.
     */
    public boolean contientCaracteristique(String caracteristique) {
        return this.valeurs.containsKey(caracteristique);
    }

    /**
     * Retourne la map des observations pour l'affichage de debug dans Typologie.
     * @return La map des observations.
     */
    public Map<String, Object> getValeurs() {
        return this.valeurs; 
    }
}