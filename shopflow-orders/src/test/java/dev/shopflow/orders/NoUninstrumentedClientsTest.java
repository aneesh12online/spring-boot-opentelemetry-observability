package dev.shopflow.orders;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * A cheap guard: HTTP clients must come from the injected builders, otherwise the
 * trace silently stops at the call (Chapter 6). This test fails the build if
 * production code creates a client by hand.
 */
class NoUninstrumentedClientsTest {

    private static final List<String> FORBIDDEN = List.of(
            "RestClient.create(", "RestClient.builder()", "new RestTemplate(", "WebClient.create(",
            "WebClient.builder()");

    @Test
    void productionCodeNeverBuildsAnHttpClientByHand() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<String> offences = files.filter(p -> p.toString().endsWith(".java"))
                    .flatMap(p -> lines(p).stream()
                            .filter(l -> FORBIDDEN.stream().anyMatch(l::contains))
                            .filter(l -> !l.trim().startsWith("//") && !l.trim().startsWith("*"))
                            .map(l -> p.getFileName() + ": " + l.trim()))
                    .toList();
            assertThat(offences).isEmpty();
        }
    }

    private static List<String> lines(Path p) {
        try {
            return Files.readAllLines(p);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
