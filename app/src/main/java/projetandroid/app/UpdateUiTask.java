package projetandroid.app;

public class UpdateUiTask implements Runnable {
    private ListViewActivity activity;
    private NetworkResult result;

    public UpdateUiTask(ListViewActivity activity, NetworkResult result) {
        this.activity = activity;
        this.result = result;
    }

    @Override
    public void run() {
        activity.afficherResultat(result);
    }
}
