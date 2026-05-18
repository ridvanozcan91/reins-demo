package io.github.ridvanozcan91.reinsdemo.compare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

/**
 * CLI: prints a side-by-side pass-rate comparison between the most recent
 * BaselineRagHarnessEvalTest and DetailedRagHarnessEvalTest reports under
 * target/reins-reports/.
 *
 * Run: mvn exec:java -Dexec.mainClass="io.github.ridvanozcan91.reinsdemo.compare.ReportCompare"
 */
public class ReportCompare {

    private static final ObjectMapper M = new ObjectMapper().registerModule(new JavaTimeModule());
    private static final Path REPORTS = Paths.get("target", "reins-reports");

    public static void main(String[] args) throws IOException {
        JsonNode baseline = latest("BaselineRagHarnessEvalTest");
        JsonNode detailed = latest("DetailedRagHarnessEvalTest");
        if (baseline == null || detailed == null) {
            System.err.println("Run `mvn test` first to generate both reports.");
            System.exit(1);
        }

        Map<String, JsonNode> baseById = indexResults(baseline);
        Map<String, JsonNode> detById = indexResults(detailed);

        System.out.println();
        System.out.println("Reins Harness Comparison: rag/v1-baseline  vs  rag/v2-detailed");
        System.out.println("Dataset: evals/faq-cases.json (10 cases, threshold 0.70)");
        System.out.println();
        System.out.printf("%-30s %-18s %-18s %s%n",
            "Case", "v1-baseline", "v2-detailed", "Delta");
        System.out.println("-".repeat(80));

        List<String> caseIds = baseById.keySet().stream().sorted().toList();
        for (String id : caseIds) {
            JsonNode b = baseById.get(id);
            JsonNode d = detById.get(id);
            String bMark = b.get("passed").asBoolean() ? "PASS" : "FAIL";
            String dMark = d.get("passed").asBoolean() ? "PASS" : "FAIL";
            double bSim = b.get("similarity").asDouble();
            double dSim = d.get("similarity").asDouble();
            String delta = String.format("%+.3f", dSim - bSim);
            System.out.printf("%-30s %-4s (%.3f)      %-4s (%.3f)      %s%n",
                id, bMark, bSim, dMark, dSim, delta);
        }
        System.out.println("-".repeat(80));
        System.out.printf("Pass rate:                     v1=%d/%d (%.0f%%)        v2=%d/%d (%.0f%%)%n",
            baseline.get("passedCases").asInt(), baseline.get("totalCases").asInt(),
            100.0 * baseline.get("passedCases").asDouble() / baseline.get("totalCases").asDouble(),
            detailed.get("passedCases").asInt(), detailed.get("totalCases").asInt(),
            100.0 * detailed.get("passedCases").asDouble() / detailed.get("totalCases").asDouble());
        System.out.printf("Avg similarity:                v1=%.3f               v2=%.3f%n",
            baseline.get("avgSimilarity").asDouble(),
            detailed.get("avgSimilarity").asDouble());
    }

    private static JsonNode latest(String prefix) throws IOException {
        if (!Files.exists(REPORTS)) return null;
        try (Stream<Path> stream = Files.list(REPORTS)) {
            Optional<Path> file = stream
                .filter(p -> p.getFileName().toString().startsWith(prefix + "-"))
                .filter(p -> p.toString().endsWith(".json"))
                .max(Comparator.comparing(Path::getFileName));
            return file.isPresent() ? M.readTree(file.get().toFile()) : null;
        }
    }

    private static Map<String, JsonNode> indexResults(JsonNode report) {
        Map<String, JsonNode> out = new LinkedHashMap<>();
        for (JsonNode r : report.get("results")) {
            out.put(r.get("caseId").asText(), r);
        }
        return out;
    }
}
