package projetandroid.shared;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class StudentDirectoryClient implements Closeable {
    private Socket socket;
    private BufferedReader lecteur;
    private PrintWriter redacteur;

    public synchronized void connecter(String hote, int port) throws IOException {
        close();
        socket = new Socket(hote, port);
        lecteur = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        redacteur = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    public synchronized boolean estConnecte() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    public synchronized List<Student> recupererGroupe(String groupe) throws IOException {
        verifierConnexion();
        redacteur.println("GET|" + groupe);

        String premiereLigne = lireLigneObligatoire();
        if (premiereLigne.startsWith("ERROR|")) {
            throw new IOException(premiereLigne.substring("ERROR|".length()));
        }
        if (!premiereLigne.startsWith("BEGIN|")) {
            throw new IOException("Reponse serveur inattendue: " + premiereLigne);
        }

        List<Student> etudiants = new ArrayList<>();
        while (true) {
            String ligne = lireLigneObligatoire();
            if ("END".equals(ligne)) {
                return etudiants;
            }
            if (ligne.startsWith("ERROR|")) {
                throw new IOException(ligne.substring("ERROR|".length()));
            }
            if (!ligne.startsWith("STUDENT|")) {
                throw new IOException("Ligne etudiant invalide: " + ligne);
            }

            String[] morceaux = ligne.split("\\|", -1);
            if (morceaux.length < 5) {
                throw new IOException("Ligne etudiant incomplete: " + ligne);
            }

            etudiants.add(new Student(
                morceaux[1],
                morceaux[2],
                morceaux[3],
                AttendanceStatus.depuisValeurReseau(morceaux[4])
            ));
        }
    }

    public synchronized void marquerAppel(String groupe, String idEtudiant, AttendanceStatus statut) throws IOException {
        verifierConnexion();
        redacteur.println("MARK|" + groupe + "|" + idEtudiant + "|" + statut.name());
        String ligne = lireLigneObligatoire();
        if (ligne.startsWith("ERROR|")) {
            throw new IOException(ligne.substring("ERROR|".length()));
        }
        if (!ligne.startsWith("OK|")) {
            throw new IOException("Reponse serveur inattendue: " + ligne);
        }
    }

    private void verifierConnexion() throws IOException {
        if (!estConnecte()) {
            throw new IOException("Client non connecte au serveur");
        }
    }

    private String lireLigneObligatoire() throws IOException {
        String ligne = lecteur.readLine();
        if (ligne == null) {
            throw new IOException("Connexion serveur fermee");
        }
        return ligne;
    }

    @Override
    public synchronized void close() throws IOException {
        IOException failure = null;

        if (redacteur != null) {
            redacteur.println("QUIT");
        }

        if (lecteur != null) {
            try {
                lecteur.close();
            } catch (IOException exceptionLecture) {
                failure = exceptionLecture;
            }
        }

        if (redacteur != null) {
            redacteur.close();
        }

        if (socket != null) {
            try {
                socket.close();
            } catch (IOException exceptionSocket) {
                failure = exceptionSocket;
            }
        }

        lecteur = null;
        redacteur = null;
        socket = null;

        if (failure != null) {
            throw failure;
        }
    }
}
