package com.horstmann.violet.teavm.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The scripts written in the Java code must give no name of one letter: once minified, TeaVM gives such names to the parameters of
 * the scripts, which then take the place of theirs, and the application fails, only in its published form.
 */
public class InlineScriptNamesTest
{
    @Test
    public void shouldGiveNoNameOfOneLetter() throws IOException
    {
        List<String> scripts = new ArrayList<String>();
        List<String> wrongNames = new ArrayList<String>();
        for (String folder : FOLDERS)
        {
            try (Stream<Path> paths = Files.walk(Path.of(folder)))
            {
                for (Path file : (Iterable<Path>) paths.filter(path -> path.toString().endsWith(".java"))::iterator)
                {
                    Matcher matcher = SCRIPT.matcher(Files.readString(file));
                    while (matcher.find())
                    {
                        scripts.add(matcher.group());
                        Matcher name = ONE_LETTER_NAME.matcher(matcher.group());
                        while (name.find())
                        {
                            wrongNames.add(file.getFileName() + ": " + name.group());
                        }
                    }
                }
            }
        }
        assertTrue(scripts.size() > 50, "Only " + scripts.size() + " scripts found");
        assertEquals(List.of(), wrongNames);
    }

    private static final String[] FOLDERS =
    {
            "src/main",
            "../violetproduct-web/src/main/java"
    };

    /** From the annotation to the method it is on */
    private static final Pattern SCRIPT = Pattern.compile("@JSBody\\(.*?\\bnative\\b", Pattern.DOTALL);

    /** A variable, the parameter of a function, of an arrow or of a catch */
    private static final Pattern ONE_LETTER_NAME = Pattern
            .compile("\\b(?:var|let|const)\\s+\\w\\b|\\bfunction\\s*\\w*\\s*\\((?:[^)]*,)?\\s*\\w\\s*[,)]|\\b\\w\\s*=>|\\bcatch\\s*\\(\\w\\)");
}
