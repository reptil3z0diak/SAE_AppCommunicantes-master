package projetandroid.shared;

public final class Student {
    private final String id;
    private final String prenom;
    private final String nom;
    private final AttendanceStatus statut;

    public Student(String id, String prenom, String nom, AttendanceStatus statut) {
        this.id = id;
        this.prenom = prenom;
        this.nom = nom;
        this.statut = statut;
    }

    public String getId() {
        return id;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getNom() {
        return nom;
    }

    public AttendanceStatus getStatut() {
        return statut;
    }

    public Student avecStatut(AttendanceStatus statutSuivant) {
        return new Student(id, prenom, nom, statutSuivant);
    }

    public String getNomAffiche() {
        return prenom + " " + nom;
    }
}
