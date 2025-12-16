package com.example.kursinisbackend.model;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Admin extends User {
    
    private String department;
    private String accessLevel; // e.g., "FULL", "LIMITED", "READ_ONLY"

    public Admin(String login, String password, String name, String surname, String phoneNumber) {
        super(login, password, name, surname, phoneNumber);
        this.accessLevel = "FULL";
    }

    public Admin(String login, String password, String name, String surname, String phoneNumber, 
                 String department, String accessLevel) {
        super(login, password, name, surname, phoneNumber);
        this.department = department;
        this.accessLevel = accessLevel;
    }

    @Override
    public String toString() {
        return "Admin: " + name + " " + surname + " [" + department + "]";
    }
}
