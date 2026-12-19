# Student import (CSV, XLSX, XML)

Task PPL-1. People writers open **Personnes → Importer un fichier**
(`/app/people/import`) to create many students from one file.

## File format

The file may be CSV, XLSX or XML; 1 MB and 2,000 student lines at most. The format comes
from the first bytes of the file, not from its name.

### CSV

- CSV (comma-separated values).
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

### XLSX

- An Excel workbook (`.xlsx`). Only the **first sheet** is read; its first non-blank row
  names the columns, with the same names as in CSV.
- The line numbers in the report are the row numbers the spreadsheet shows. Blank rows are
  skipped.
- Cells are read as saved: a formula gives its last saved value, and a number loses its
  trailing zeros. A registration number typed as a number keeps its digits, but leading
  zeros are already lost in the spreadsheet; type such numbers as text.
- The old binary format (`.xls`) is refused with a message asking for `.xlsx` or CSV.

### XML

- A root element holds one element per student; each student holds one element per column.
  Attributes of the student element count as columns too. Element names follow the same
  rules as CSV column names:

  ```xml
  <etudiants>
    <etudiant>
      <nom>Rakoto</nom>
      <prenom>Hery</prenom>
      <email>hery.rakoto@example.org</email>
      <matricule>2026-0001</matricule>
    </etudiant>
  </etudiants>
  ```

- The report names the line where each student element starts.
- Document type declarations and external entities are not read (protection against XXE,
  XML external entity attacks). Deeper nesting and a column repeated in one student are
  refused.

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
- `shared.text.TableFile` finds the format and reads the bytes: `CsvText` for CSV,
  `XlsxSheet` for XLSX and `XmlTable` for XML. They use the JDK only (zip and the streaming
  XML parser); no library was added.
- `platform.web.StudentImportServlet` and `WEB-INF/views/people/import.jsp`.

The result sheet import (task ASM-2) uses the same reader and accepts CSV and XLSX.
