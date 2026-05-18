package projetandroid.app;

import java.util.List;
import projetandroid.shared.AttendanceStatus;
import projetandroid.shared.Student;

public class NetworkThread extends Thread {
    public static final String ACTION_LOAD = "LOAD";
    public static final String ACTION_MARK = "MARK";

    private String action;
    private String hote;
    private int port;
    private String groupe;
    private String idEtudiant;
    private boolean present;
    private TaskListener listener;

    public NetworkThread(String action, String hote, int port, String groupe, TaskListener listener) {
        this.action = action;
        this.hote = hote;
        this.port = port;
        this.groupe = groupe;
        this.listener = listener;
    }

    public NetworkThread(String action, String groupe, String idEtudiant, boolean present, TaskListener listener) {
        this.action = action;
        this.groupe = groupe;
        this.idEtudiant = idEtudiant;
        this.present = present;
        this.listener = listener;
    }

    @Override
    public void run() {
        if (ACTION_LOAD.equals(action)) {
            chargerGroupe();
        } else if (ACTION_MARK.equals(action)) {
            marquerEtudiant();
        }
    }

    private void chargerGroupe() {
        try {
            List<Student> students = ClientManager.getInstance().recupererGroupe(hote, port, groupe);
            NetworkResult result = new NetworkResult(ACTION_LOAD, true, "Groupe charge");

            for (int i = 0; i < students.size(); i++) {
                Student student = students.get(i);
                result.ids.add(student.getId());
                result.etudiants.add(student.getNomAffiche());
                result.presents.add(student.getStatut() != AttendanceStatus.ABSENT);
            }

            listener.onTaskComplete(result);
        } catch (Exception exception) {
            listener.onTaskComplete(new NetworkResult(ACTION_LOAD, false, exception.getMessage()));
        }
    }

    private void marquerEtudiant() {
        try {
            ClientManager.getInstance().marquer(groupe, idEtudiant, present);
            listener.onTaskComplete(new NetworkResult(ACTION_MARK, true, "Appel mis a jour"));
        } catch (Exception exception) {
            listener.onTaskComplete(new NetworkResult(ACTION_MARK, false, exception.getMessage()));
        }
    }
}
