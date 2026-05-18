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
