package com.dess.institution.docs;

import com.dess.institution.InstitutionModule;
import com.dess.institution.application.ImportPreview;
import com.dess.institution.application.ImportProblem;
import com.dess.institution.application.InstitutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @brief Keeps docs/institution-configuration-guide.md true (issue #146).
 *
 * <p>The example in the guide must import without a problem, and every row of the error table must
 * be produced, word for word and with the same rule, by one small mistake in that example.</p>
 */
class InstitutionConfigurationGuideTest
{
    private static final Path GUIDE = Path.of("..", "docs", "institution-configuration-guide.md");
    private static final Pattern ROW = Pattern.compile("^\\| `([^`]+)` \\| `(.+)` \\| .*\\|$", Pattern.MULTILINE);

    @TempDir
    Path tmp;

    String guide;
    String example;
    InstitutionService service;

    @BeforeEach
    void setUp() throws IOException
    {
        guide = Files.readString(GUIDE);
        Matcher block = Pattern.compile("## A complete example.*?```xml\\n(.*?)```", Pattern.DOTALL).matcher(guide);
        assertTrue(block.find(), "the guide must contain an XML example");
        example = block.group(1);
        service = InstitutionModule.open(tmp.resolve("institution.xml")).institutionService();
    }

    @Test
    void theExampleValidatesAsWritten()
    {
        ImportPreview preview = check(example);

        assertEquals(List.of(), preview.problems());
        assertEquals("Example School", preview.incoming().name());
        assertEquals(6, preview.diff().addedUnits().size());
    }

    @Test
    void everyDocumentedErrorIsTheRealMessage()
    {
        List<ImportProblem> produced = new ArrayList<>();

        for (String broken : mistakes())
        {
            ImportPreview preview = check(broken);
            assertTrue(!preview.valid(), "each mistake must be refused:\n" + broken);
            produced.addAll(preview.problems());
        }

        Matcher row = ROW.matcher(guide.substring(guide.indexOf("## Common errors")));
        int rows = 0;

        while (row.find())
        {
            rows++;
            String rule = row.group(1);
            String message = row.group(2);

            assertTrue(produced.stream().anyMatch(p -> p.rule().equals(rule) && p.message().equals(message)),
                       "documented error not produced: " + rule + " | " + message + "\nproduced: "
                       + produced.stream().map(p -> p.rule() + " | " + p.message()).toList());
        }

        assertEquals(16, rows, "every error row must be checked");
    }

    private ImportPreview check(String xml)
    {
        return service.previewImport(xml.getBytes(StandardCharsets.UTF_8), "guide.xml");
    }

    private String change(String from, String to)
    {
        assertTrue(example.contains(from), "the example changed; update the mistake: " + from);

        return example.replaceFirst(Pattern.quote(from), Matcher.quoteReplacement(to));
    }

    private List<String> mistakes()
    {
        String yearType = "<type code=\"YEAR\" label=\"Year\">";
        String lawYear = "<unit id=\"law-l1\" code=\"L1\" name=\"Law year 1\" type=\"YEAR\"/>";
        String schoolChildren = "type=\"SCHOOL\">\n            <children>";
        String lawValues = "<value key=\"head\">Rabe Marie</value>";

        return List.of(
            change("<value key=\"email\">law@example.org</value>\n                    </values>",
                   "<value key=\"email\">law@example.org</value>"),
            change("<type code=\"SCHOOL\" label=\"School\"/>", "<type label=\"School\"/>"),
            change("type=\"EMAIL\"", "type=\"COLOR\""),
            change("code=\"SCHOOL_MAIN\"", "code=\"bad code\""),
            change(yearType, "<type code=\"Program\" label=\"Program again\"/>\n        " + yearType),
            change("<allow parent=\"PROGRAM\" child=\"YEAR\"/>",
                   "<allow parent=\"PROGRAM\" child=\"YEAR\"/>\n        <allow parent=\"PROGRAM\" child=\"GROUP\"/>"),
            change("<allow parent=\"PROGRAM\" child=\"YEAR\"/>",
                   "<allow parent=\"PROGRAM\" child=\"YEAR\"/>\n        <allow parent=\"YEAR\" child=\"YEAR\"/>"),
            change("name=\"Law\" type=\"PROGRAM\"", "name=\"Law\" type=\"PROGRAMME\""),
            change(schoolChildren, schoolChildren
                                   + "\n                <unit id=\"extra\" code=\"L1\" name=\"Law year 1\" type=\"YEAR\"/>"),
            change(lawYear, lawYear + "\n                        "
                            + "<unit id=\"law-l1b\" code=\"l1\" name=\"Law year 1 bis\" type=\"YEAR\"/>"),
            change("id=\"program-it\"", "id=\"program-law\""),
            change("<allow parent=\"PROGRAM\" child=\"YEAR\"/>",
                   "<allow parent=\"PROGRAM\" child=\"YEAR\"/>\n        <allow parent=\"YEAR\" child=\"PROGRAM\"/>"),
            change(lawValues, ""),
            change(lawValues, lawValues + "<value key=\"phone\">123</value>"),
            change("law@example.org", "law-at-example"),
            change("<value key=\"capacity\">45</value>", "<value key=\"capacity\">45.5</value>")
        );
    }
}
