package projetandroid.app;

import java.io.IOException;
import java.util.List;
import projetandroid.shared.AttendanceStatus;
import projetandroid.shared.Student;
import projetandroid.shared.StudentDirectoryClient;

public class ClientManager {
    private static ClientManager instance;
    private StudentDirectoryClient client;
    private String hoteCourant;
    private int portCourant;

    private ClientManager() {
        client = new StudentDirectoryClient();
    }

    public static synchronized ClientManager getInstance() {
        if (instance == null) {
            instance = new ClientManager();
        }
        return instance;
    }

    public synchronized List<Student> recupererGroupe(String hote, int port, String groupe) throws IOException {
        if (!client.estConnecte() || !hote.equals(hoteCourant) || port != portCourant) {
            client.connecter(hote, port);
            hoteCourant = hote;
            portCourant = port;
        }
        return client.recupererGroupe(groupe);
    }

    public synchronized void marquer(String groupe, String id, boolean present) throws IOException {
        AttendanceStatus statut;
        if (present) {
            statut = AttendanceStatus.PRESENT;
        } else {
            statut = AttendanceStatus.ABSENT;
        }
        client.marquerAppel(groupe, id, statut);
    }
}
