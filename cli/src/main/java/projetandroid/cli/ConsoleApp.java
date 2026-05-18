package projetandroid.cli;

import java.io.IOException;
import java.util.Scanner;
import projetandroid.shared.StudentDirectoryClient;

public final class ConsoleApp {
    private ConsoleApp() {
    }

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage : java projetandroid.cli.ConsoleApp <hostname> <port>");
            System.exit(1);
        }

        String hote = args[0];
        int port;
        try {
            port = Integer.parseInt(args[1]);
        } catch (NumberFormatException exception) {
            System.err.println("Port invalide : " + args[1]);
            System.exit(1);
            return;
        }

        try (StudentDirectoryClient client = new StudentDirectoryClient(); Scanner scanner = new Scanner(System.in)) {
            client.connecter(hote, port);
            new ConsoleController(client, scanner).executer();
        } catch (IOException exception) {
            System.err.println("Erreur de connexion : " + exception.getMessage());
            System.exit(1);
        }
    }
}
