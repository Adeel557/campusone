package edu.campusone.model;

/** Academic department / faculty. */
public class Department {
    private int id;
    private String code;
    private String name;
    private String building;
    private String hod;

    public Department() {
    }

    public Department(int id, String code, String name, String building, String hod) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.building = building;
        this.hod = hod;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public String getHod() {
        return hod;
    }

    public void setHod(String hod) {
        this.hod = hod;
    }

    @Override
    public String toString() {
        return name;
    }
}
