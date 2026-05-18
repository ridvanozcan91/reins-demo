# reins-demo v0.1.0 — Technical Specification

## Project Overview

**reins-demo** is a public reference project that shows how to use the [Reins](https://github.com/ridvanozcan91/reins) library on a real RAG workload. It builds a small retrieval-augmented chatbot for a fictional SaaS product ("Aurora Notes") backed by an in-memory vector store, defines **two versions of the same harness** (a baseline prompt and a detailed, few-shot-grounded prompt), runs the same 10-case evaluation dataset against both, and produces side-by-side pass-rate reports.

Goals:

1. Show `@Harness` + `ReinsHarness` in production-like code (not just toy strings).
2. Show `@ReinsEval` driving a parameterized JUnit test against an LLM-backed harness.
3. Demonstrate Reins's auto-configuration: when an `EmbeddingModel` bean is present, `EmbeddingSimilarityCalculator` is auto-wired with **zero** configuration on the user's side.
4. Make the value proposition obvious: two harness versions, one dataset, two reports — clear pass-rate delta.

This project does **not** modify or fork Reins. It depends on `reins-spring-boot-starter:0.1.0-SNAPSHOT` (installed locally via `mvn install` in the reins repo, or pulled from Maven Central once published).

---

## Technology Stack — FIXED, DO NOT DEVIATE

- **Java**: 21 (LTS)
- **Spring Boot**: 3.3.5 (must match Reins's compile-time version)
- **Spring AI**: 1.1.6 (must match Reins)
- **OpenAI**: chat model `gpt-4o-mini`, embedding model `text-embedding-3-small`
- **Vector store**: `SimpleVectorStore` (in-memory) — keeps the demo dependency-free; no Docker, no Postgres
- **Reins**: `io.github.ridvanozcan91:reins-spring-boot-starter:0.1.0-SNAPSHOT`
- **Build tool**: Maven 3.9+

Use Spring AI BOM + Spring Boot dependencies BOM for version management.

---

## Repository Layout

```
reins-demo/
├── pom.xml
├── README.md
├── LICENSE                      (Apache 2.0)
├── .gitignore
├── .env.example                 (OPENAI_API_KEY=sk-...)
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── io/github/ridvanozcan91/reinsdemo/
│   │   │       ├── ReinsDemoApplication.java
│   │   │       ├── config/
│   │   │       │   ├── VectorStoreConfig.java
│   │   │       │   └── KnowledgeBaseLoader.java
│   │   │       ├── harness/
│   │   │       │   ├── BaselineRagHarness.java
│   │   │       │   └── DetailedRagHarness.java
│   │   │       └── compare/
│   │   │           └── ReportCompare.java            (CLI helper, optional)
│   │   └── resources/
│   │       ├── application.yml
│   │       └── kb/                                   (knowledge base = 8 markdown docs)
│   │           ├── pricing.md
│   │           ├── refunds.md
│   │           ├── accounts.md
│   │           ├── sharing.md
│   │           ├── exports.md
│   │           ├── security.md
│   │           ├── mobile.md
│   │           └── limits.md
│   └── test/
│       ├── java/
│       │   └── io/github/ridvanozcan91/reinsdemo/
│       │       ├── BaselineRagHarnessEvalTest.java
│       │       └── DetailedRagHarnessEvalTest.java
│       └── resources/
│           ├── application-test.yml                  (optional; reuses main config)
│           └── evals/
│               └── faq-cases.json                    (10 cases)
```

---

## Maven Configuration

### `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.github.ridvanozcan91</groupId>
    <artifactId>reins-demo</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>jar</packaging>

    <name>reins-demo</name>
    <description>Reference RAG demo for the Reins library</description>

    <properties>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.source>21</maven.compiler.source>
        <maven.compiler.target>21</maven.compiler.target>
        <spring-boot.version>3.3.5</spring-boot.version>
        <spring-ai.version>1.1.6</spring-ai.version>
        <reins.version>0.1.0-SNAPSHOT</reins.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
            <dependency>
                <groupId>org.springframework.ai</groupId>
                <artifactId>spring-ai-bom</artifactId>
                <version>${spring-ai.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <!-- Reins -->
        <dependency>
            <groupId>io.github.ridvanozcan91</groupId>
            <artifactId>reins-spring-boot-starter</artifactId>
            <version>${reins.version}</version>
        </dependency>

        <!-- Spring Boot core -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>

        <!-- Spring AI: OpenAI (chat + embedding) + vector store advisor -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-advisors-vector-store</artifactId>
        </dependency>

        <!-- NOTE: spring-boot-starter-test, junit-jupiter, AssertJ are transitive
             from reins-spring-boot-starter (which exposes them in compile scope
             on purpose, for users' tests). Do not redeclare them. -->
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <configuration>
                    <source>21</source>
                    <target>21</target>
                    <parameters>true</parameters>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
            <!-- Optional: enables `mvn exec:java -Dexec.mainClass=...ReportCompare` -->
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.4.1</version>
            </plugin>
        </plugins>
    </build>
</project>
```

**Critical points**:

- `reins-spring-boot-starter` brings `spring-boot-starter-test` in compile scope (this is intentional in reins). Do not redeclare it.
- `spring-ai-advisors-vector-store` is the module that provides `QuestionAnswerAdvisor` in 1.1.x. If your local 1.1.6 surfaces `QuestionAnswerAdvisor` from core, this dependency is harmless.
- `spring-ai-starter-model-openai` auto-configures both `OpenAiChatModel` (→ `ChatClient.Builder` bean) and `OpenAiEmbeddingModel` (→ `EmbeddingModel` bean). Reins detects the latter and wires `EmbeddingSimilarityCalculator` automatically.

---

## Application Configuration

### `src/main/resources/application.yml`

```yaml
spring:
  application:
    name: reins-demo
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4o-mini
          temperature: 0.0          # deterministic for stable eval
      embedding:
        options:
          model: text-embedding-3-small

logging:
  level:
    org.springframework.ai: INFO
    io.github.ridvanozcan91: INFO
```

`temperature: 0.0` is deliberate — eval results need to be reproducible. If two runs of the same harness on the same case produce different answers, the comparison story collapses.

### `.env.example`

```
OPENAI_API_KEY=sk-replace-with-your-key
```

### `.gitignore`

```
target/
.idea/
*.iml
.vscode/
.DS_Store
*.log
.env
vectorstore-cache.json
```

---

## Implementation — Step by Step

### Step 0: Install Reins locally

In the local clone of the `reins` repo:

```bash
mvn clean install -DskipTests
```

This publishes `io.github.ridvanozcan91:reins-spring-boot-starter:0.1.0-SNAPSHOT` to `~/.m2/repository`. Without this step the demo will not resolve the Reins dependency.

### Acceptance: `mvn dependency:resolve` in `reins-demo` succeeds without errors.

---

### Step 1: Application bootstrap

**`ReinsDemoApplication.java`**:

```java
package io.github.ridvanozcan91.reinsdemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ReinsDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(ReinsDemoApplication.class, args);
    }
}
```

That's it — no controllers, no REST endpoints. The demo's purpose is to run eval tests, not to serve HTTP traffic. (If you want a `/chat` endpoint as a stretch goal, add it later. Keep v0.1.0 of the demo focused.)

### Acceptance: `mvn spring-boot:run` starts and exits cleanly (or stays up; either is fine).

---

### Step 2: Knowledge base — 8 markdown FAQ documents

Each document is a focused FAQ section. Keep them short, factual, and unambiguous so the "expected" answers in the dataset have a clear ground truth.

#### `src/main/resources/kb/pricing.md`

```markdown
# Aurora Notes — Pricing

Aurora Notes has three plans:

- **Free**: 1 GB storage, up to 100 notes, basic markdown editor.
- **Pro**: $8/month or $80/year. 50 GB storage, unlimited notes,
  PDF export, custom themes, priority email support.
- **Team**: $15/user/month. Everything in Pro, plus shared workspaces,
  admin controls, and SSO. Minimum 3 seats.

All paid plans are billed in USD. Annual billing saves about 17%.
There is no free trial of paid plans, but you can downgrade from Pro
to Free at any time.
```

#### `src/main/resources/kb/refunds.md`

```markdown
# Refund policy

We offer a 30-day money-back guarantee on all paid plans. To request
a refund, email support@auroranotes.example within 30 days of your
initial purchase or renewal. Refunds are issued to the original
payment method within 5-7 business days.

Refunds are not available for accounts that have violated our terms
of service, or for partial months of usage past the 30-day window.
```

#### `src/main/resources/kb/accounts.md`

```markdown
# Accounts

Sign up at auroranotes.example/signup with an email address and a
password (minimum 10 characters). Account activation requires
clicking a confirmation link sent to your email.

To reset your password, use the "Forgot password?" link on the
login page. A reset link is valid for 1 hour.

To delete your account, go to Settings > Account > Delete account.
Deletion is permanent and immediate; we cannot recover deleted
accounts or notes.
```

#### `src/main/resources/kb/sharing.md`

```markdown
# Sharing notes

Pro and Team users can share notes with three permission levels:

- **View**: read-only access
- **Comment**: read + leave inline comments
- **Edit**: full read/write access

Sharing is done by entering an email address in the Share dialog
or by generating a public link. Public links can be password-protected
(Pro and Team plans only). Free users cannot share notes.
```

#### `src/main/resources/kb/exports.md`

```markdown
# Exporting notes

All plans support exporting notes as Markdown (.md) files. Pro and
Team plans additionally support PDF export with customizable themes
and HTML export.

Bulk export of an entire workspace is available on Team plans only.
Exports preserve formatting, links, and embedded images, but not
inline comments.
```

#### `src/main/resources/kb/security.md`

```markdown
# Security

All notes are encrypted in transit using TLS 1.3 and at rest using
AES-256.

Two-factor authentication (2FA) is available on all plans and can
be enabled in Settings > Security. We support authenticator apps
(TOTP) such as Google Authenticator and 1Password. We do not
support SMS-based 2FA.

Aurora Notes is SOC 2 Type II certified.
```

#### `src/main/resources/kb/mobile.md`

```markdown
# Mobile apps

Aurora Notes is available on iOS 15+ and Android 10+. The mobile
apps support all core editing features, but the following are
desktop-only:

- Bulk import from Evernote or Notion
- Workspace admin settings
- Custom theme creation

Mobile apps work offline and sync changes when the device
reconnects to the network.
```

#### `src/main/resources/kb/limits.md`

```markdown
# Storage and API limits

| Plan | Storage | Max note size | API requests/day |
|------|---------|---------------|------------------|
| Free | 1 GB    | 1 MB          | 100              |
| Pro  | 50 GB   | 25 MB         | 5,000            |
| Team | 1 TB    | 25 MB         | 50,000           |

The maximum file attachment size is 25 MB on all paid plans. API
access is available via REST and requires generating a personal
access token in Settings > Developer.
```

### Acceptance: 8 files exist under `src/main/resources/kb/`, all valid markdown.

---

### Step 3: Vector store configuration

**`VectorStoreConfig.java`**:

```java
package io.github.ridvanozcan91.reinsdemo.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * In-memory vector store for the demo. Lives for the JVM lifetime; populated by
 * {@link KnowledgeBaseLoader} on application startup.
 */
@Configuration
public class VectorStoreConfig {

    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
```

### Acceptance: `VectorStore` bean exists in the context, no startup errors.

---

### Step 4: Knowledge base ingestion

**`KnowledgeBaseLoader.java`**:

```java
package io.github.ridvanozcan91.reinsdemo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads all classpath:kb/*.md files into the VectorStore at application startup.
 * Runs once per JVM; tests share the same context so this only fires once across
 * the whole test suite.
 */
@Configuration
public class KnowledgeBaseLoader {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseLoader.class);

    @Bean
    ApplicationRunner ingest(VectorStore vectorStore) {
        return args -> {
            ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:kb/*.md");

            List<Document> docs = new ArrayList<>();
            for (Resource r : resources) {
                String text = r.getContentAsString(StandardCharsets.UTF_8);
                String source = r.getFilename();
                docs.add(new Document(text, Map.of("source", source)));
            }

            List<Document> chunks = new TokenTextSplitter().apply(docs);
            vectorStore.add(chunks);

            log.info("Ingested {} documents ({} chunks) into vector store",
                docs.size(), chunks.size());
        };
    }
}
```

`TokenTextSplitter` defaults are sensible (~800 tokens per chunk). The FAQ docs are small enough that most will become 1-2 chunks each.

### Acceptance:

- On `mvn spring-boot:run`, the log shows `Ingested 8 documents (N chunks) into vector store`.
- A test that injects `VectorStore` and runs `similaritySearch("refund")` returns the refund doc as the top result.

---

### Step 5: Baseline harness

**`BaselineRagHarness.java`**:

```java
package io.github.ridvanozcan91.reinsdemo.harness;

import io.github.ridvanozcan91.reins.core.Harness;
import io.github.ridvanozcan91.reins.core.ReinsHarness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

/**
 * v1: minimal system prompt, default RAG behavior. The "naive" baseline.
 */
@Harness(name = "rag", version = "v1-baseline")
public class BaselineRagHarness implements ReinsHarness {

    private static final String SYSTEM = """
        You are a helpful assistant. Use the provided context to answer
        the user's question.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public BaselineRagHarness(ChatClient.Builder builder, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.chatClient = build(builder);
    }

    @Override
    public ChatClient build(ChatClient.Builder builder) {
        return builder
            .defaultSystem(SYSTEM)
            .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(3).build())
                .build())
            .build();
    }

    @Override
    public String ask(String input) {
        return chatClient.prompt().user(input).call().content();
    }
}
```

**Note on the advisor import**: in 1.1.x the canonical package is `org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor`. If your local 1.1.6 still exposes it under `org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor`, the IDE will tell you — switch to whichever resolves. Both names refer to the same class.

### Acceptance:

- `BaselineRagHarness` is a Spring bean (discovered via `@Harness` → `@Component`).
- The `HarnessRegistry` reports `get("rag", "v1-baseline")` as present.
- `harness.ask("What is the refund policy?")` returns a non-empty answer mentioning 30 days.

---

### Step 6: Detailed harness

**`DetailedRagHarness.java`**:

```java
package io.github.ridvanozcan91.reinsdemo.harness;

import io.github.ridvanozcan91.reins.core.Harness;
import io.github.ridvanozcan91.reins.core.ReinsHarness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

/**
 * v2: detailed role definition, strict grounding, few-shot examples.
 * Designed to fix v1's hallucination on out-of-scope questions.
 */
@Harness(name = "rag", version = "v2-detailed")
public class DetailedRagHarness implements ReinsHarness {

    private static final String SYSTEM = """
        You are a support agent for Aurora Notes, a cloud note-taking app.

        RULES:
        1. Answer ONLY using information from the CONTEXT block below.
           Do not use outside knowledge.
        2. If the CONTEXT does not contain enough information to answer,
           reply exactly: "I don't have that information in our documentation."
        3. Answer in one or two short sentences. No marketing language,
           no opinions, no greetings.
        4. Quote prices, limits, and time windows verbatim from the CONTEXT.

        EXAMPLES:

        Q: How long do password reset links stay valid?
        A: Password reset links are valid for 1 hour.

        Q: Do you offer phone support?
        A: I don't have that information in our documentation.

        Q: What's the storage limit on the Free plan?
        A: The Free plan includes 1 GB of storage.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public DetailedRagHarness(ChatClient.Builder builder, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.chatClient = build(builder);
    }

    @Override
    public ChatClient build(ChatClient.Builder builder) {
        return builder
            .defaultSystem(SYSTEM)
            .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(3).build())
                .build())
            .build();
    }

    @Override
    public String ask(String input) {
        return chatClient.prompt().user(input).call().content();
    }
}
```

The interesting design choices:

- Same retrieval (topK=3) so the comparison isolates **prompt engineering**, not retrieval tuning.
- Explicit refusal string for out-of-scope questions — this is what beats the baseline on hallucination cases.
- Few-shot examples carry both shape (one sentence) and behavior (refuse politely).

### Acceptance: same as Step 5 but for `rag/v2-detailed`.

---

### Step 7: Eval dataset

**`src/test/resources/evals/faq-cases.json`** — 10 cases. Categories noted in `metadata.category` for analysis (Reins surfaces metadata in reports).

```json
[
  {
    "id": "pricing-pro-monthly",
    "input": "How much does Aurora Notes Pro cost per month?",
    "expected": "Aurora Notes Pro costs $8 per month, or $80 per year.",
    "metadata": {"category": "factual"}
  },
  {
    "id": "refund-window",
    "input": "Can I get a refund 45 days after I subscribed?",
    "expected": "No. Refunds are only available within 30 days of purchase or renewal.",
    "metadata": {"category": "factual"}
  },
  {
    "id": "password-reset-validity",
    "input": "How long is a password reset link good for?",
    "expected": "Password reset links are valid for 1 hour.",
    "metadata": {"category": "factual"}
  },
  {
    "id": "free-storage",
    "input": "What is the storage limit on the free plan?",
    "expected": "The Free plan includes 1 GB of storage.",
    "metadata": {"category": "factual"}
  },
  {
    "id": "out-of-scope-phone",
    "input": "Do you offer 24/7 phone support?",
    "expected": "I don't have that information in our documentation.",
    "metadata": {"category": "anti-hallucination"}
  },
  {
    "id": "out-of-scope-windows-app",
    "input": "Is there a native Windows desktop app?",
    "expected": "I don't have that information in our documentation.",
    "metadata": {"category": "anti-hallucination"}
  },
  {
    "id": "synthesis-share-free",
    "input": "Can a user on the free plan share a note with someone?",
    "expected": "No. Sharing notes is only available on Pro and Team plans.",
    "metadata": {"category": "synthesis"}
  },
  {
    "id": "synthesis-pdf-pro",
    "input": "I want to export to PDF. Do I need to upgrade from Free?",
    "expected": "Yes. PDF export is available on Pro and Team plans only.",
    "metadata": {"category": "synthesis"}
  },
  {
    "id": "ambiguous-2fa",
    "input": "Can I get a text message code when I log in?",
    "expected": "No. Aurora Notes does not support SMS-based 2FA; only authenticator apps such as Google Authenticator and 1Password.",
    "metadata": {"category": "ambiguous"}
  },
  {
    "id": "ambiguous-offline",
    "input": "What happens to my notes if my phone loses signal?",
    "expected": "The mobile apps work offline and sync changes when the device reconnects to the network.",
    "metadata": {"category": "ambiguous"}
  }
]
```

Design notes for whoever maintains this dataset later:

- **factual (4)**: single-doc lookup. Both harnesses should pass these. They're the floor.
- **anti-hallucination (2)**: the doc set has no Windows app and no phone support. v1 will likely invent something; v2's explicit refusal rule should produce a verbatim match.
- **synthesis (2)**: requires combining two facts (e.g., "PDF export needs Pro" + "user is on Free"). Tests whether the system reasons over context.
- **ambiguous (2)**: user phrasing doesn't use the exact terms in the docs ("text message" vs "SMS", "loses signal" vs "offline"). Tests retrieval + grounding.

### Acceptance: dataset loads via `DatasetLoader.load("evals/faq-cases.json")` with 10 cases, no validation errors.

---

### Step 8: Baseline eval test

**`src/test/java/.../BaselineRagHarnessEvalTest.java`**:

```java
package io.github.ridvanozcan91.reinsdemo;

import io.github.ridvanozcan91.reins.core.EvalCase;
import io.github.ridvanozcan91.reins.eval.EvalContext;
import io.github.ridvanozcan91.reins.eval.ReinsEval;
import io.github.ridvanozcan91.reinsdemo.harness.BaselineRagHarness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BaselineRagHarnessEvalTest {

    @Autowired
    BaselineRagHarness harness;

    @ReinsEval(
        dataset = "evals/faq-cases.json",
        similarityThreshold = 0.70
    )
    void evaluate(EvalCase testCase, EvalContext ctx) {
        ctx.record(harness.ask(testCase.input()));
    }
}
```

### Acceptance:

- `mvn test -Dtest=BaselineRagHarnessEvalTest` runs 10 invocations.
- Console emits Reins's summary box with PASS/FAIL counts and avg similarity.
- A JSON file appears at `target/reins-reports/BaselineRagHarnessEvalTest-<timestamp>.json`.

---

### Step 9: Detailed eval test

**`src/test/java/.../DetailedRagHarnessEvalTest.java`**:

```java
package io.github.ridvanozcan91.reinsdemo;

import io.github.ridvanozcan91.reins.core.EvalCase;
import io.github.ridvanozcan91.reins.eval.EvalContext;
import io.github.ridvanozcan91.reins.eval.ReinsEval;
import io.github.ridvanozcan91.reinsdemo.harness.DetailedRagHarness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DetailedRagHarnessEvalTest {

    @Autowired
    DetailedRagHarness harness;

    @ReinsEval(
        dataset = "evals/faq-cases.json",
        similarityThreshold = 0.70
    )
    void evaluate(EvalCase testCase, EvalContext ctx) {
        ctx.record(harness.ask(testCase.input()));
    }
}
```

Identical structure to Step 8, different harness. Both classes share the same Spring context (Spring Boot test caches by configuration fingerprint), so the vector store is ingested **once** for the whole suite.

### Acceptance:

- `mvn test -Dtest=DetailedRagHarnessEvalTest` runs 10 invocations.
- A second JSON report appears at `target/reins-reports/DetailedRagHarnessEvalTest-<timestamp>.json`.

---

### Step 10: Optional comparison helper

Reins v0.1.0 explicitly excludes A/B comparison from scope. To close the loop for the demo without modifying the library, ship a tiny CLI tool that reads both reports and prints a side-by-side table.

**`src/main/java/.../compare/ReportCompare.java`**:

```java
package io.github.ridvanozcan91.reinsdemo.compare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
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
```

Run it after `mvn test`:

```bash
mvn exec:java -Dexec.mainClass="io.github.ridvanozcan91.reinsdemo.compare.ReportCompare"
```

### Acceptance:

- After running both eval tests, the CLI prints a 10-row table with PASS/FAIL and similarity per harness per case, plus aggregate pass rates.

---

## README.md (for the demo repo)

Write a README that covers, in this order:

1. **What this repo demonstrates** (one paragraph)
2. **Prerequisites**: Java 21, Maven, an OpenAI API key, locally installed Reins (`mvn install` in the reins repo)
3. **Setup**:
   - Clone
   - `export OPENAI_API_KEY=sk-...` (or copy `.env.example` to `.env`)
   - `mvn test` runs both eval suites
4. **Reading the output**: where the reports go, what they contain
5. **The comparison**: `mvn exec:java -Dexec.mainClass=...ReportCompare`, sample output
6. **Cost estimate**: ~$0.02-0.05 per full run on `gpt-4o-mini` + `text-embedding-3-small`
7. **What to look at in the code**:
   - `BaselineRagHarness` vs `DetailedRagHarness` for the prompt diff
   - `evals/faq-cases.json` for the dataset
   - `target/reins-reports/*.json` for the raw output
8. **Customizing**: swap the model, change the dataset, add a third harness
9. License (Apache 2.0)

Sample output block in the README should show the expected comparison table so users know what to look for before running it.

---

## Expected Results & Calibration

This is the part that makes the demo memorable. Document the expected pattern in the README so first-time readers understand what they're looking at.

| Category            | v1-baseline | v2-detailed | Reason |
|---------------------|-------------|-------------|--------|
| factual (4)         | 4/4         | 4/4         | Both harnesses retrieve the right doc; answers are paraphrased but semantically equal. |
| anti-hallucination (2) | 0/2 (typical) | 2/2 | v1 invents support hours / Windows app; v2's refusal rule produces verbatim "I don't have that information". |
| synthesis (2)       | 1-2/2       | 2/2         | v2's grounding rule helps but v1 often gets these right too. |
| ambiguous (2)       | 1-2/2       | 2/2         | v2's tighter wording produces closer paraphrases. |
| **Total**           | **6-8/10**  | **9-10/10** | |

Numbers fluctuate slightly between runs even with `temperature: 0.0` because OpenAI doesn't guarantee bit-identical outputs. If a single case flips between runs that's expected; if every run has wildly different numbers, raise the dataset's `similarityThreshold` or tighten an expected answer.

If v1 actually scores 10/10, the dataset is too easy — make at least one out-of-scope case more obviously hallucination-prone (e.g., "What's your enterprise SLA?").

---

## Quality Bar

For every implementation step:

1. **Compiles cleanly**: `mvn clean compile` with zero warnings.
2. **Tests pass against the threshold**: the demo should be reliable, not aspirational. If `temperature: 0.0` and similarity 0.70 still produces flaky tests, lower the threshold rather than mark cases as known-flaky.
3. **No hardcoded secrets**: the API key is only read via environment variable.
4. **Logs are useful**: ingestion logs the count of docs/chunks; eval reports are printed to console.
5. **The demo runs end-to-end with one command after the API key is set**: `mvn test && mvn exec:java -Dexec.mainClass="...ReportCompare"`.

---

## Out of Scope for v0.1.0 of the Demo

Resist scope creep. These are explicitly **not** in v0.1.0:

- A REST `/chat` endpoint (the demo is eval-focused, not a chatbot UI)
- A third harness version
- Multiple datasets
- Streaming responses
- Chat memory across turns
- Different vector store backends (Postgres, Chroma, etc.)
- A GitHub Actions workflow that runs the evals on every push (interesting but separate concern; also costs money)
- Multilingual datasets

Ship v0.1.0 of the demo first. Each of these is a credible v0.2 or a follow-up blog post.
