package com.dess.people.application;

import java.util.List;

/**
 * One student line of an imported file and what the check found on it.
 *
 * @param lineNumber         line number in the file, counted from 1 with the header line
 * @param firstName          first name as read from the file
 * @param lastName           last name as read from the file
 * @param email              email address as read from the file
 * @param registrationNumber registration number as read from the file
 * @param problems           readable reasons why the line is refused; empty when it is accepted
 */
public record StudentImportLine(int lineNumber, String firstName, String lastName, String email,
                                String registrationNumber, List<String> problems)
{
    public StudentImportLine
    {
        firstName = firstName == null ? "" : firstName;
        lastName = lastName == null ? "" : lastName;
        email = email == null ? "" : email;
        registrationNumber = registrationNumber == null ? "" : registrationNumber;
        problems = List.copyOf(problems);
    }

    /**
     * @brief Tells whether the line can be imported.
     * @return true when no problem was found
     */
    public boolean accepted()
    {
        return problems.isEmpty();
    }

    /**
     * @return first and last name, for the report table
     */
    public String displayName()
    {
        return (firstName.trim() + " " + lastName.trim()).trim();
    }
}
