package projetandroid.shared;

public enum AttendanceStatus {
    UNKNOWN,
    PRESENT,
    ABSENT;

    public static AttendanceStatus depuisValeurReseau(String valeur) {
        for (AttendanceStatus statut : values()) {
            if (statut.name().equalsIgnoreCase(valeur)) {
                return statut;
            }
        }
        return UNKNOWN;
    }
}
