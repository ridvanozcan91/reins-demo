package io.github.rozlabs.reinsdemo;

import io.github.rozlabs.reins.core.EvalCase;
import io.github.rozlabs.reins.eval.EvalContext;
import io.github.rozlabs.reins.eval.ReinsEval;
import io.github.rozlabs.reinsdemo.harness.BaselineRagHarness;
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
