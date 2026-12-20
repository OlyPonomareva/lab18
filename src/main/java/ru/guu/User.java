package ru.guu;

// Имена полей совпадают с ключами в JSON. В базе id назначается заново.
public class User {
    public int id;
    public String name;
    public String email;

    public User(int id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    @Override
    public String toString() {
        return email + " (" + name + ")";
    }
}
