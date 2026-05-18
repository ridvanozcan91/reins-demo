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
