package de.jplag.java_cpg.ai

import de.fraunhofer.aisec.cpg.TranslationContext
import de.fraunhofer.aisec.cpg.graph.declarations.Method
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit
import de.fraunhofer.aisec.cpg.graph.methods
import de.fraunhofer.aisec.cpg.passes.ProgramDependenceGraphPass
import de.fraunhofer.aisec.cpg.passes.TranslationUnitPass
import de.fraunhofer.aisec.cpg.passes.configuration.DependsOn
import java.util.function.Consumer

@DependsOn(ProgramDependenceGraphPass::class)
class AiMethodPass(ctx: TranslationContext) : TranslationUnitPass(ctx) {
    //passes have to be in kotlin!

    /**
     * Empty cleanup method.
     */
    override fun cleanup() {
        // Nothing to do
    }

    override fun accept(p0: TranslationUnit) {
        val visitedLinesRecorder = VisitedLinesRecorder()
        val methods: List<Method> = p0.methods
        for (method in methods) {
            if (method.hasBody()) {     // also constructors: without them their code would be reported as dead
                analyseMethod(method, visitedLinesRecorder)
            }
        }
        deadLinesCallback!!.accept(visitedLinesRecorder.deadLinesCount)
        deadCountCallback!!.accept(visitedLinesRecorder.deadCodeCount)
    }

    fun analyseMethod(method: Method, visitedLinesRecorder: VisitedLinesRecorder) {
        val abstractInterpretation = AbstractInterpretation(visitedLinesRecorder, removeDeadCode)
        AbstractInterpretation.setContinueOnError(continueOnError)
        runCatching {
            abstractInterpretation.runSingleMethod(method)
        }.onFailure { t ->
            log.error("AI pass failed for method: ${method.name}", t)
            throw t
        }
    }

    companion object AiMethodPassCompanion {
        var removeDeadCode: Boolean = true
        var continueOnError: Boolean = false
        var deadLinesCallback: Consumer<Int>? = null
        var deadCountCallback: Consumer<Int>? = null
    }

}
