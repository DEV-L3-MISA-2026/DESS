# Student import (CSV)

Task PPL-1. People writers open **Personnes → Importer un fichier**
(`/app/people/import`) to create many students from one file.

## File format

- CSV (comma-separated values), 1 MB and 2,000 student lines at most.
- Separator: comma, semicolon or tab. The first line decides.
- Encoding: UTF-8, with or without a byte order mark, or the Windows-1252 file that
  Excel saves as "CSV (séparateur : point-virgule)".
- The first line names the columns, in any order. French and English names work, with
  or without accents:

  | Column | Accepted names |
  | --- | --- |
  | Last name | `nom`, `lastName`, `surname`, `nom de famille` |
  | First name | `prenom`, `prénom`, `firstName`, `givenName` |
  | Email | `email`, `e-mail`, `mail`, `courriel`, `adresse e-mail` |
  | Registration number | `matricule`, `registrationNumber`, `numéro d'inscription`, `numéro étudiant` |

- Quoted fields may hold separators, doubled quotes (`""`) and line breaks.
- An unknown column is refused instead of being ignored silently.

The page offers a sample file (`etudiants.csv`).

## Checks

Each line goes through the same rules as the student form
(`StudentInputValidator`). The service also refuses:

- an email or registration number used twice in the file (the message names the first line);
- an email already used by any person, and a registration number already used by a student;
- a line with more values than the header has columns.

## All or nothing

Students are created only when every line is accepted. The import runs in one transaction:
if a save still fails after the check (someone created the same student meanwhile), the
whole file is rolled back and the page names the line. A file is never half imported.

**Vérifier seulement** runs the checks and creates nothing.

## Code

- `people.application.StudentImportService` and `StudentImportServiceImpl`.
- `people.application.impl.StudentCsvReader` reads the bytes.
- `platform.web.StudentImportServlet` and `WEB-INF/views/people/import.jsp`.

XLSX and XML import are not done yet.
