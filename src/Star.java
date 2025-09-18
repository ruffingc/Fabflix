public class Star {
    private final String name;

    private final String dob;

    private String id;

    public Star(String name, String dob) {
        this.name = name;
        this.dob = dob;
        this.id = null;
    }

    public String getName() {
        return name;
    }

    public String getDob() {
        return dob;
    }

    public String getID() {
        return id;
    }

    public void setID(String id) {
        this.id = id;
    }

    public String toString() {

        return "Name:" + getName() + ", " + (getID() != null ? "ID: " + getID() + ", ": "") +
                "Dob:" + getDob();
    }
}
