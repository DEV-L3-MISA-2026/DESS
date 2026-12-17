# Institution configuration guide

This guide explains how to write a valid institution configuration file for DESS. The file
describes the organizational structure: the kinds of units, the relations allowed between them,
and the tree of units itself. It does not hold operational data such as students or timetables.

`InstitutionConfigurationGuideTest` checks this guide. The example below must validate as
written, and every error message in the error table must be the exact text the application
produces.

## Where the file lives

| Item | Value |
| --- | --- |
| Default path | `config/institution.xml`, relative to the WildFly working directory |
| Override | system property `dess.institution.config`, or environment variable `DESS_INSTITUTION_CONFIG` |
| Schema | `dess-app/src/main/resources/institution.xsd` |
| Backup | the previous file is kept as `institution.xml.bak` |

On first launch, the setup pages (`/app/institution/setup`) write the file for you in two
steps: the institution, then the structure, drawn as a graph of unit types with their relations
and attributes. **Edit structure** opens the
same pages later. To start from a file you wrote, use **Or import an XML file** on the first setup
step. The file is checked first and nothing is saved if it has a problem. To import a file over an
existing institution, reset the institution first.

## File structure

```text
institution               id, code, name, description?
├── unitTypes             required, may be empty
│   └── type*             code, label, description?
│       └── attributes?
│           └── attribute*  key, label, type, required? (default false), description?, default?
├── allowedParentChildPairs?
│   └── allow*            parent, child
└── units?
    └── unit*             id, code, name, type, description?
        ├── values?
        │   └── value*    key, text content
        └── children?
            └── unit*     (same structure, nested to any depth)
```

`?` marks an optional element or attribute, and `*` marks one that may repeat. The order of the
three sections is fixed: `unitTypes`, then `allowedParentChildPairs`, then `units`.

### Identifiers and codes

| Field | Format | Unique within |
| --- | --- | --- |
| `institution/@id`, `unit/@id` | any text without spaces, at most 100 characters | the whole file |
| `institution/@code`, `type/@code`, `unit/@code` | a letter or digit, then letters, digits, `_`, `.` or `-`; at most 100 characters | see the rules below |
| `attribute/@key`, `value/@key` | a letter, then letters, digits or `_` | one type (attributes) or one unit (values) |

Keep unit `id` values stable. Other modules refer to a unit by its `id`, so changing an `id` in the
file breaks those references. You can rename a `code` or a `name` freely.

### Unit types

A unit type is a kind of unit, such as a faculty, a department or a class. DESS has no built-in
types: every type comes from this file.

- A type key (`code`) must be unique, **without regard to case**. `FACULTY` and `Faculty` cannot
  both exist.
- `label` is required. It is the name shown in the editor. Like every name in the file, it needs at
  least one letter and may only use letters, digits, spaces and `' - _ . , ( ) & /`.

### Custom attributes

A type can declare attributes. Each unit of that type then stores values for them.

| `type` | Accepted value |
| --- | --- |
| `TEXT` | any text |
| `NUMBER` | a whole number, for example `30` |
| `DECIMAL` | a decimal number, for example `12.5` |
| `BOOLEAN` | `true` or `false` |
| `DATE` | an ISO date `yyyy-MM-dd`, for example `2024-09-01` |
| `EMAIL` | an e-mail address |
| `URL` | an absolute `http` or `https` URL |

- `required="true"` means that every unit of the type must have a value.
- `default` is used when a unit has no value. It must match the type.
- A unit cannot have a value for a key that its type does not declare.

### The parent-child matrix

`allowedParentChildPairs` lists which type may be placed **directly** under which other type.
A unit can have a parent only when the pair `parent type → child type` is in the matrix.

- Both types of a pair must exist.
- A type cannot be its own parent (`<allow parent="A" child="A"/>` is refused).
- Root units, which have no parent, may use any type.
- Each pair may appear only once.
- A pair cannot exist in both directions: if `A → B` is allowed, `B → A` is refused.

### Units

Units are nested: a `unit` inside `children` is a child of the enclosing unit.

- A unit `code` must be unique **among the children of one parent**, without regard to case. All
  root units share one scope. The same code may be used again under another parent, for example
  one `L1` year in each program.
- The parent's type must allow the child's type in the matrix.
- Required attributes must have a value, and every value must match its attribute type.

## A complete example

This file describes a small school with two programs. Each program has its own `L1` year, which
is allowed because the parents differ.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<institution id="inst-example" code="EXAMPLE_SCHOOL" name="Example School"
             description="Small example from the configuration guide">
    <unitTypes>
        <type code="SCHOOL" label="School"/>
        <type code="PROGRAM" label="Program">
            <attributes>
                <attribute key="head" label="Program head" type="TEXT" required="true"/>
                <attribute key="email" label="E-mail address" type="EMAIL"/>
            </attributes>
        </type>
        <type code="YEAR" label="Year">
            <attributes>
                <attribute key="capacity" label="Capacity" type="NUMBER" default="30"/>
            </attributes>
        </type>
    </unitTypes>

    <allowedParentChildPairs>
        <allow parent="SCHOOL" child="PROGRAM"/>
        <allow parent="PROGRAM" child="YEAR"/>
    </allowedParentChildPairs>

    <units>
        <unit id="school" code="SCHOOL_MAIN" name="Example School" type="SCHOOL">
            <children>
                <unit id="program-law" code="LAW" name="Law" type="PROGRAM">
                    <values>
                        <value key="head">Rabe Marie</value>
                        <value key="email">law@example.org</value>
                    </values>
                    <children>
                        <unit id="law-l1" code="L1" name="Law year 1" type="YEAR"/>
                    </children>
                </unit>
                <unit id="program-it" code="IT" name="Computer science" type="PROGRAM">
                    <values>
                        <value key="head">Rakoto Jean</value>
                    </values>
                    <children>
                        <unit id="it-l1" code="L1" name="Computer science year 1" type="YEAR">
                            <values>
                                <value key="capacity">45</value>
                            </values>
                        </unit>
                        <unit id="it-l2" code="L2" name="Computer science year 2" type="YEAR"/>
                    </children>
                </unit>
            </children>
        </unit>
    </units>
</institution>
```

## How errors are reported

The import report puts each problem in one of three groups:

1. **XML syntax**: the file is not well-formed XML, for example a tag is not closed. The report
   gives the line and column. Fix this first, because nothing else can be checked until it is
   fixed.
2. **Schema (institution.xsd)**: the XML is well formed but breaks the structure, for example a
   required attribute is missing or a value has the wrong format. The rule name starts with
   `cvc-`, and the report gives the line and column.
3. **Business rules**: the structure is valid but the content breaks a DESS rule. The rule names
   are listed below. The message names the unit, type or relation, and the report gives the line
   where that element starts.

Every problem is reported at once, not only the first one.

## Common errors

The messages below use the example file with one mistake added.

| Rule | Message | Cause and fix |
| --- | --- | --- |
| `xml-syntax` | `The element type "values" must be terminated by the matching end-tag "</values>".` | A tag is not closed. Close it or remove it. |
| `cvc-complex-type.4` | `Attribute 'code' must appear on element 'type'.` | A required attribute is missing. Add it. |
| `cvc-enumeration-valid` | `Value 'COLOR' is not facet-valid with respect to enumeration '[TEXT, NUMBER, DECIMAL, BOOLEAN, DATE, EMAIL, URL]'. It must be a value from the enumeration.` | The attribute `type` is not one of the seven supported types. |
| `cvc-pattern-valid` | `Value 'bad code' is not facet-valid with respect to pattern '[A-Za-z0-9][A-Za-z0-9_.\-]*' for type 'Code'.` | A code contains a space or a forbidden character. Use letters, digits, `_`, `.` or `-`. |
| `type-unique-key` | `Type 'Program': duplicate type key (same key as 'PROGRAM')` | Two types have the same key, ignoring case. Keep one, or rename the other. |
| `pair-unknown-type` | `Allowed relation PROGRAM → GROUP: child type 'GROUP' does not exist` | The matrix names a type that is not declared. Declare the type, or fix the spelling. |
| `pair-self-parent` | `Allowed relation YEAR → YEAR: a type cannot be its own parent` | Remove the pair. To nest similar units, declare a separate type for the inner level. |
| `unit-type` | `Unit 'Law' (LAW): type 'PROGRAMME' does not exist` | The unit uses a type that is not declared. Fix the `type` attribute. |
| `unit-allowed-relation` | `Unit 'Law year 1' (L1): forbidden relation, a unit of type 'YEAR' cannot have a unit of type 'SCHOOL' as parent` | The matrix does not allow this child under this parent. Move the unit, or add the pair to the matrix. |
| `unit-code-unique` | `Unit 'Law year 1 bis' (l1): duplicate code 'l1' under 'Law' (LAW), already used by 'Law year 1' (L1)` | Two children of one parent share a code, ignoring case. Rename one of them. |
| `unit-identifier` | `Unit 'Computer science' (IT): duplicate identifier 'program-law'` | Two units share an `id`. Every `id` must be unique in the file. |
| `pair-reverse` | `Allowed relation YEAR → PROGRAM: the reverse relation PROGRAM → YEAR already exists` | A type cannot contain its own parent type. Keep one direction. |
| `attribute-value` | `Unit 'Law' (LAW): required attribute 'head' is missing` | Add a `<value key="head">` to the unit. |
| `attribute-value` | `Unit 'Law' (LAW): attribute 'phone' is not defined for type 'PROGRAM'` | Declare the attribute on the type, or remove the value. |
| `attribute-value` | `Unit 'Law' (LAW), attribute 'email': 'law-at-example' is not a valid e-mail address` | The value does not match the attribute type. |
| `attribute-value` | `Unit 'Computer science year 1' (L1), attribute 'capacity': '45.5' is not a valid number for type NUMBER` | `NUMBER` takes whole numbers only. Use `DECIMAL` for fractions. |

## Changing a configuration safely

1. Download the current file with **Download XML** on the first step of **Edit structure**. It is
   written from memory and checked first.
2. Edit it.
3. Select **Reset institution** on the institution page. The removed file is kept as
   `institution.xml.bak`.
4. Import the edited file on the first setup step. If it has a problem, nothing is saved and the
   report lists every problem.

Multi-campus institutions and units shared between faculties are discussed in
[architecture_farany.md](architecture_farany.md), section 12.
