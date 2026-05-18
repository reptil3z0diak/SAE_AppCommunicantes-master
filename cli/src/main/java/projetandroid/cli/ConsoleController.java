package projetandroid.cli;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import projetandroid.shared.AttendanceStatus;
import projetandroid.shared.Student;
import projetandroid.shared.StudentDirectoryClient;

public final class ConsoleController {
    private final StudentDirectoryClient client;
    private final Scanner scanner;

    public ConsoleController(StudentDirectoryClient client, Scanner scanner) {
        this.client = client;
        this.scanner = scanner;
    }

    public void executer() throws IOException {
        String groupeCourant = null;

        while (true) {
            if (groupeCourant == null || groupeCourant.isBlank()) {
                System.out.print("Nom du groupe (ou quit) : ");
                groupeCourant = scanner.nextLine().trim();
                if ("quit".equalsIgnoreCase(groupeCourant)) {
                    return;
                }
            }

            List<Student> etudiants = client.recupererGroupe(groupeCourant);
            afficherEtudiants(groupeCourant, etudiants);
            groupeCourant = gererBoucleAppel(groupeCourant, etudiants);
            if ("quit".equalsIgnoreCase(groupeCourant)) {
                return;
            }
        }
    }

    private String gererBoucleAppel(String groupeCourant, List<Student> etudiants) throws IOException {
        while (true) {
            System.out.print("Commande [p n|a n|g|q] : ");
            String commande = scanner.nextLine().trim();

            if (commande.equalsIgnoreCase("q") || commande.equalsIgnoreCase("quit")) {
                return "quit";
            }

            if (commande.equalsIgnoreCase("g")) {
                return null;
            }

            String[] morceaux = commande.split("\\s+");
            if (morceaux.length != 2) {
                System.out.println("Commande invalide.");
                continue;
            }

            AttendanceStatus statutSuivant;
            if (morceaux[0].equalsIgnoreCase("p")) {
                statutSuivant = AttendanceStatus.PRESENT;
            } else if (morceaux[0].equalsIgnoreCase("a")) {
                statutSuivant = AttendanceStatus.ABSENT;
            } else {
                System.out.println("Commande invalide.");
                continue;
            }

            int index;
            try {
                index = Integer.parseInt(morceaux[1]) - 1;
            } catch (NumberFormatException exception) {
                System.out.println("Numero invalide.");
                continue;
            }

            if (index < 0 || index >= etudiants.size()) {
                System.out.println("Numero hors limites.");
                continue;
            }

            Student etudiant = etudiants.get(index);
            client.marquerAppel(groupeCourant, etudiant.getId(), statutSuivant);
            etudiants.set(index, etudiant.avecStatut(statutSuivant));
            afficherEtudiants(groupeCourant, etudiants);
        }
    }

    private void afficherEtudiants(String groupe, List<Student> etudiants) {
        System.out.println();
        System.out.println("Groupe " + groupe);
        for (int i = 0; i < etudiants.size(); i++) {
            Student etudiant = etudiants.get(i);
            System.out.println((i + 1) + ". [" + etudiant.getStatut() + "] " + etudiant.getNomAffiche());
        }
        System.out.println();
    }
}
