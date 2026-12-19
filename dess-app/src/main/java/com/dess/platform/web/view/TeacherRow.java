package com.dess.platform.web.view;

import java.util.Objects;

/** One teacher row on the people page. */
public final class TeacherRow
{
    private final long id;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String academicRank;
    private final Badge status;

    public TeacherRow(long id, String firstName, String lastName, String email,
                      String academicRank, boolean active)
    {
        this.id = id;
        this.firstName = Objects.requireNonNull(firstName, "firstName is required");
        this.lastName = Objects.requireNonNull(lastName, "lastName is required");
        this.email = Objects.requireNonNull(email, "email is required");
        this.academicRank = Objects.requireNonNull(academicRank, "academicRank is required");
        this.status = Badge.active(active);
    }

    public long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getAcademicRank() { return academicRank; }
    public Badge getStatus() { return status; }
    public String getName()
    {
        return (firstName + " " + lastName).trim();
    }

    public String getInitials()
    {
        StringBuilder initials = new StringBuilder();
        if (!firstName.isBlank()) {
            initials.append(Character.toUpperCase(firstName.strip().charAt(0)));
        }
        if (!lastName.isBlank()) {
            initials.append(Character.toUpperCase(lastName.strip().charAt(0)));
        }
        return initials.isEmpty() ? "?" : initials.toString();
    }
}
