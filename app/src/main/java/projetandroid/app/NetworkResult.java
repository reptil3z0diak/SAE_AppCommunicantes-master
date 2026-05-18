package projetandroid.app;

import java.util.ArrayList;

public class NetworkResult {
    public String action;
    public boolean success;
    public String message;
    public ArrayList<String> ids;
    public ArrayList<String> etudiants;
    public ArrayList<Boolean> presents;

    public NetworkResult(String action, boolean success, String message) {
        this.action = action;
        this.success = success;
        this.message = message;
        this.ids = new ArrayList<>();
        this.etudiants = new ArrayList<>();
        this.presents = new ArrayList<>();
    }
}
