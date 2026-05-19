# reins-demo

A reference RAG demo for the [Reins](https://github.com/roz-labs/reins) library. It builds a small retrieval-augmented chatbot for a fictional SaaS product ("Aurora Notes") backed by an in-memory vector store, defines **two versions of the same harness** (a baseline prompt and a detailed, few-shot-grounded prompt), runs the same 10-case evaluation dataset against both, and produces side-by-side pass-rate reports. Everything runs locally on Ollama — no API keys, no Docker, no external services.

## Prerequisites

- **Java 21** and **Maven 3.9+**
- **[Ollama](https://ollama.com)** installed and running on `localhost:11434`
- Models pulled locally:
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ```

**Reins** is pulled from Maven Central — no local clone required. The dependency is already declared in `pom.xml`:

```xml
<dependency>
    <groupId>io.github.roz-labs</groupId>
    <artifactId>reins-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

Verify Ollama is up: `curl http://localhost:11434/api/tags` should list both models.

## Setup

```bash
git clone https://github.com/roz-labs/reins-demo.git
cd reins-demo
mvn test
```

`mvn test` runs both eval suites against your local Ollama. Expect 5-10 minutes on a typical laptop (20 chat calls + ~20 embedding calls, all local). On an Apple Silicon Mac with `llama3.2` (3B), expect closer to 1-2 minutes.

## Reading the output

Each eval class writes a JSON report to `target/reins-reports/`:

```
target/reins-reports/
  BaselineRagHarnessEvalTest-<timestamp>.json
  DetailedRagHarnessEvalTest-<timestamp>.json
```

Each report contains the test class name, total/passed case counts, average similarity score, and a per-case breakdown with input, expected, actual, similarity, pass/fail, and latency.

## The comparison

After running the tests, print a side-by-side comparison:

```bash
mvn exec:java -Dexec.mainClass="io.github.rozlabs.reinsdemo.compare.ReportCompare"
```

Sample output:

```
Reins Harness Comparison: rag/v1-baseline  vs  rag/v2-detailed
Dataset: evals/faq-cases.json (10 cases, threshold 0.70)

Case                           v1-baseline        v2-detailed        Delta
--------------------------------------------------------------------------------
ambiguous-2fa                  PASS (0.756)      FAIL (0.539)      -0.217
ambiguous-offline              FAIL (0.625)      FAIL (0.425)      -0.201
free-storage                   PASS (0.795)      PASS (0.910)      +0.115
out-of-scope-phone             FAIL (0.587)      PASS (1.000)      +0.413
out-of-scope-windows-app       FAIL (0.572)      FAIL (0.535)      -0.036
password-reset-validity        PASS (0.889)      PASS (0.927)      +0.039
pricing-pro-monthly            PASS (0.940)      PASS (0.923)      -0.017
refund-window                  PASS (0.701)      PASS (0.831)      +0.131
synthesis-pdf-pro              PASS (0.843)      PASS (0.863)      +0.020
synthesis-share-free           PASS (0.708)      PASS (0.746)      +0.039
--------------------------------------------------------------------------------
Pass rate:                     v1=7/10 (70%)        v2=7/10 (70%)
Avg similarity:                v1=0.742               v2=0.770
```

## Hardware note

`llama3.2` (3B, ~2 GB download, ~3 GB resident) is comfortable on any 8 GB+ laptop. On Apple Silicon it runs at >30 tokens/s; on CPU-only x86 expect 10-20 tokens/s.

For higher baseline quality on a 16 GB+ machine, swap `llama3.2` → `llama3.1:8b` in `src/main/resources/application.yml` (and `ollama pull llama3.1:8b` first). Expect higher baseline pass rates and a smaller v1-vs-v2 delta.

## What to look at in the code

- `src/main/java/io/github/roz-labs/reinsdemo/harness/BaselineRagHarness.java` — v1, the minimal prompt.
- `src/main/java/io/github/roz-labs/reinsdemo/harness/DetailedRagHarness.java` — v2, role + strict grounding + few-shot. Diff this against v1 to see exactly what changed.
- `src/test/resources/evals/faq-cases.json` — the 10-case dataset, with categories (factual, anti-hallucination, synthesis, ambiguous).
- `src/test/java/.../BaselineRagHarnessEvalTest.java` and `DetailedRagHarnessEvalTest.java` — the `@ReinsEval` test classes. Note how little code they contain.
- `target/reins-reports/*.json` — the raw eval output.

The Reins auto-configuration story: this project has an `EmbeddingModel` bean (from `spring-ai-starter-model-ollama`), and Reins's starter detects it and wires `EmbeddingSimilarityCalculator` with zero configuration. No similarity-scorer code lives in this repo.

## Customizing

- **Swap the model**: edit `src/main/resources/application.yml`. Any Spring AI provider works (Ollama, OpenAI, Anthropic, etc.) — the harness code does not change.
- **Change the dataset**: edit `src/test/resources/evals/faq-cases.json`, or point `@ReinsEval(dataset = ...)` at a different file.
- **Add a third harness**: drop another `@Harness(name = "rag", version = "v3-...")` class next to the two existing ones. Add a matching `*EvalTest` class.
- **Tighten or loosen the threshold**: change `similarityThreshold` in the `@ReinsEval` annotation. Local small models often need 0.65 for verbosely-correct answers.

## License

Apache 2.0. See `LICENSE`.

---

## Results from a real run

Captured against this repo at the current commit on Apple Silicon, with `llama3.2` (3B) + `nomic-embed-text` at temperature 0:

- **Pass rates**: v1-baseline = 7/10, v2-detailed = 7/10
- **Avg similarity**: v1 = 0.742, v2 = 0.770
- **Model**: `llama3.2` + `nomic-embed-text` (Ollama, local)
- **Hardware**: Apple Silicon Mac (full suite completes in ~1 minute)

The pass-rate tie hides the actual story: v2-detailed wins decisively on the anti-hallucination case `out-of-scope-phone` (+0.413, FAIL → PASS via verbatim refusal) and on every factual/synthesis case it tightens the wording, but its strict grounding rule causes it to refuse on `ambiguous-2fa` where v1's looser prompt happened to retrieve and use the relevant context — illustrating that prompt engineering is a tradeoff, not a free win, and that aggregate metrics need to be read alongside the per-case breakdown.
