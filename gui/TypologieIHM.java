package gui;

import lib.*;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import org.graphstream.graph.*;
import org.graphstream.graph.implementations.SingleGraph;
import org.graphstream.stream.file.FileSinkImages;
import org.graphstream.stream.file.FileSinkImages.LayoutPolicy;
import org.graphstream.stream.file.FileSinkImages.OutputType;

public class TypologieIHM extends JFrame {

    private Typologie typologie;
    private JPanel panelQuestions;
    private JTextArea zoneResultat;
    private Graph graph;
    private JButton boutonExporter;

    private Map<String, JTextField> champs = new HashMap<>();

    public TypologieIHM() {
        super("Classification");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Choix fichier XML -----------------------------------
        JButton boutonChoisirXML = new JButton("Choisir un fichier XML");
        add(boutonChoisirXML, BorderLayout.NORTH);

        // Panel questions -------------------------------------
        panelQuestions = new JPanel(new GridLayout(0, 2, 5, 5));
        add(new JScrollPane(panelQuestions), BorderLayout.CENTER);

        // Panel en bas : résultats et bouton export ------------

        JPanel panelBas = new JPanel(new BorderLayout());

        zoneResultat = new JTextArea(6, 40);
        zoneResultat.setEditable(false);
        zoneResultat.setLineWrap(true);
        zoneResultat.setWrapStyleWord(true);
        panelBas.add(new JScrollPane(zoneResultat), BorderLayout.CENTER);

        boutonExporter = new JButton("Exporter le graphe");
        boutonExporter.setEnabled(false);
        panelBas.add(boutonExporter, BorderLayout.EAST);

        add(panelBas, BorderLayout.SOUTH);

        // Action choix du fichier XML ----------------------------
        boutonChoisirXML.addActionListener(e -> chargerXML());

        // Action pour exporter graphe -----------------------------------
        boutonExporter.addActionListener(e -> exporterGraphe());
    }

    // Méthode pour charger le fichier XML -------------------------
    private void chargerXML() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Choisir un fichier XML");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers XML", "xml"));

        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File fichierXML = fileChooser.getSelectedFile();

        try {
            typologie = new Typologie(fichierXML.getPath());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erreur lors du chargement du XML :\n" + e.getMessage(),
                "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setTitle("Classification CKOALA – " + fichierXML.getName());
        // Afficher les questions
        construireQuestions();
        boutonExporter.setEnabled(true);

        // Initialiser et afficher le graphe
        initialiserGraphe();
        zoneResultat.setText("Fichier chargé avec succès.\n");
    }

    private void construireQuestions() {
        panelQuestions.removeAll();
        champs.clear();

        Map<String, Caracteristique> questions = typologie.getQuestionsFusionnees();

        for (Caracteristique carac : questions.values()) {
            JLabel label = new JLabel(carac.getIntitule());
            JTextField champ = new JTextField();

            // Écoute dynamique
            champ.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) { 
                    classificationDynamique(); 
                }
                @Override
                public void removeUpdate(DocumentEvent e) { 
                    classificationDynamique(); 
                }
                @Override
                public void changedUpdate(DocumentEvent e) { 
                    classificationDynamique(); 
                }
            });

            panelQuestions.add(label);
            panelQuestions.add(champ);
            champs.put(carac.getIntitule(), champ);
        }

        panelQuestions.revalidate();
        panelQuestions.repaint();
    }

    // Classification dynamique ------------------------------------------
    private void classificationDynamique() {
        if (typologie == null) return;

        //Observation
        Observation obs = new Observation(new HashMap<>());
        for (Map.Entry<String, JTextField> entry : champs.entrySet()) {
            String intitule = entry.getKey();
            String texte = entry.getValue().getText().trim();
            if (!texte.isEmpty()) {
                Object valeur;
                try { valeur = Double.parseDouble(texte.replace(',', '.')); }
                catch (NumberFormatException e) { valeur = texte; }
                obs.ajouterValeur(intitule, valeur);
            }
        }

        // Classer
        List<Categorie> resultats = typologie.classer(obs);
        zoneResultat.setText("");
        if (resultats.isEmpty()) {
            zoneResultat.append("Aucune catégorie ne correspond.\n");
        } else {
            zoneResultat.append("Catégories correspondantes :\n");
            for (Categorie c : resultats) zoneResultat.append(" - " + c.getNom() + "\n");
        }

        mettreAJourGraphe(resultats);
    }

    // Graphe GraphStream ---------------------------------------------

    // Méthode pour initialiser le graphe -----------------------------
    private void initialiserGraphe() {
        graph = new SingleGraph("Typologie");

        // Style pour le graphe
        
        graph.setAttribute("ui.stylesheet",
            "node {" +
            "   size: 30px; " +
            "   text-background-color: white;" +
            "   text-padding: 3px, 2px; " +
            "   text-size: 16px; " +
            "   text-color: black;" +
            "   fill-color: red;" +
            "}" +
            "node.green {" +
            "   fill-color: green;" +
            "}" +
            "node.red {" +
            "   fill-color: red;" +
            "}"
        );

        // Ajouter noeuds
        for (Categorie cat : typologie.getCategories()) {
            Node n = graph.addNode(cat.getNom());
            n.setAttribute("ui.label", cat.getNom());
        }

        // Ajouter arêtes
        for (Categorie cat : typologie.getCategories()) {
            if (cat.getMere() != null) {
                try {
                    graph.addEdge(cat.getMere().getNom() + "->" + cat.getNom(),
                            cat.getMere().getNom(), cat.getNom(), true);
                } catch (Exception ignored) {}
            }
        }

        // Affichage
        graph.display();
    }

    // Méthode pour mettre à jour le graphe dynamiquement  ------------------------
    private void mettreAJourGraphe(List<Categorie> compatibles) {
        if (graph == null) return;

        // Mettre tous les noeuds en rouge
        for (Node n : graph) {
            n.setAttribute("ui.class", "red");
            n.setAttribute("ui.label", n.getAttribute("ui.label"));
        }

        // Mettre en valeur les noeuds correspondant à la classification
        for (Categorie c : compatibles) {
            Categorie current = c;
            while (current != null) {
                Node n = graph.getNode(current.getNom());
                if (n != null) {
                    n.setAttribute("ui.class", "green");
                    n.setAttribute("ui.label", n.getAttribute("ui.label"));
                }
                current = current.getMere(); 
            }
        }
    }

    // Exporter le graphe en PNG -------------------------------------
    
    private void exporterGraphe() {
        if (graph == null) return;

        try {
            // Création de l'image
            FileSinkImages pic = FileSinkImages.createDefault();
            pic.setOutputType(FileSinkImages.OutputType.PNG);
            pic.setLayoutPolicy(FileSinkImages.LayoutPolicy.COMPUTED_FULLY_AT_NEW_IMAGE);

            // Ecriture du fichier
            pic.writeAll(graph, "typologie_resultat.png");
            JOptionPane.showMessageDialog(this, "Graphe exporté : typologie_resultat.png");

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Erreur lors de l'export : " + e.getMessage());
        }
    }


    // Main -----------------------------------------
    public static void main(String[] args) {
        System.setProperty("org.graphstream.ui", "swing"); 
        SwingUtilities.invokeLater(() -> new TypologieIHM().setVisible(true));
    }

}
