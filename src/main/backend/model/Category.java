package backend.model;

public enum Category {
    MATHEMATICS("Math"),
    SCIENCE("Science"),
    PROGRAMMING("Programming");

    private final String portalName;

    Category(String portalName) {
        this.portalName = portalName;
    }

    public String portalName() {
        return portalName;
    }
}
