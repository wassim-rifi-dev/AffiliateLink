package ma.youcode.affiliatelink;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Logs never contain personal data: no email, name, IP, password or token.
 * Prod logs are shipped as JSON (ECS) to a log collector, where they are kept and read by many people.
 * Scans every log statement of src/main/java: the logged values and the keys of the message.
 */
class NoPersonalDataInLogsTest {

    private static final Path SOURCES = Path.of("src/main/java");

    /** log.info(...); log.warn(...); ... possibly on several lines. */
    private static final Pattern LOG_STATEMENT =
            Pattern.compile("\\blog\\.(?:trace|debug|info|warn|error)\\((.*?)\\);", Pattern.DOTALL);

    private static final Pattern STRING_LITERAL = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"");

    /** Values passed to the log (string literals removed). authentication.getName() is the login email. */
    private static final Pattern FORBIDDEN_VALUE = Pattern.compile(
            "(?i)\\w*(email|password|token|firstname|lastname|fullname|username|companyname|iphash|ipaddress"
                    + "|advertiserkey)\\w*|getRemoteAddr|\\b(authentication|principal|auth)\\.getName\\(");

    /** Keys written in the message, such as "email={}". */
    private static final Pattern FORBIDDEN_KEY = Pattern.compile(
            "(?i)\\b(e-?mail|ip|ipHash|password|token|accessToken|refreshToken|firstName|lastName|fullName"
                    + "|username|companyName)=");

    @Test
    void logStatements_neverContainPersonalData() throws IOException {
        List<String> violations = new ArrayList<>();

        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher statement = LOG_STATEMENT.matcher(Files.readString(file));
                while (statement.find()) {
                    String arguments = statement.group(1);
                    String values = STRING_LITERAL.matcher(arguments).replaceAll("\"\"");
                    if (FORBIDDEN_VALUE.matcher(values).find() || FORBIDDEN_KEY.matcher(arguments).find()) {
                        violations.add(SOURCES.relativize(file) + ": " + statement.group().replaceAll("\\s+", " "));
                    }
                }
            }
        }

        assertThat(violations).as("log statements with personal data").isEmpty();
    }
}
