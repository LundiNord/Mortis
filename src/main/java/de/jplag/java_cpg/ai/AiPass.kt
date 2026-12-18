package de.jplag.java_cpg.ai

import de.fraunhofer.aisec.cpg.TranslationContext
import de.fraunhofer.aisec.cpg.TranslationResult
import de.fraunhofer.aisec.cpg.graph.Component
import de.fraunhofer.aisec.cpg.graph.Node
import de.fraunhofer.aisec.cpg.graph.declarations.Namespace
import de.fraunhofer.aisec.cpg.graph.records
import de.fraunhofer.aisec.cpg.passes.ProgramDependenceGraphPass
import de.fraunhofer.aisec.cpg.passes.TranslationResultPass
import de.fraunhofer.aisec.cpg.passes.configuration.DependsOn
import java.net.URI
import java.util.function.Consumer

/**
 * A CPG Pass performing Abstract Interpretation on the CPG Translation Result.
 */
@DependsOn(ProgramDependenceGraphPass::class)
class AiPass(ctx: TranslationContext) : TranslationResultPass(ctx) {
    //passes have to be in kotlin!

    /**
     * Empty cleanup method.
     */
    override fun cleanup() {
        // Nothing to do
    }

    override fun accept(p0: TranslationResult) {
        val visitedLinesRecorder = VisitedLinesRecorder()
        AbstractInterpretation.setContinueOnError(continueOnError)
        assert(p0.components.size == 1)
        val comp: Component = p0.components.first()
        // entry points are the classes with a "public static void main" method, whatever the file is called
        val mainUnits = comp.translationUnits.filter { tu ->
            tu.records.any { record -> record.methods.any { it.name.localName == "main" && it.isStatic && it.hasBody() } }
        }
        for (translationUnit in mainUnits) {
            runCatching {
                AbstractInterpretation(visitedLinesRecorder, removeDeadCode).runMain(translationUnit)
            }.onFailure { t ->
                log.error("AI pass failed for translation unit: ${translationUnit.name}", t)
                throw t
            }
        }
        if (mainUnits.isEmpty()) {
            // nothing was executed: no code can be detected as dead
            deadLinesCallback!!.accept(0)
            deadCountCallback!!.accept(0)
            return
        }
        //find dead methods and classes
        try {
            for (translationUnit in comp.translationUnits) {
                for (recordDeclaration in translationUnit.records.toList()) {
                    if (checkIfCompletelyDead(recordDeclaration, visitedLinesRecorder)) {
                        if (removeDeadCode) {
                            translationUnit.declarationEdges.removeIf { it.end == recordDeclaration }
                            for (ns in translationUnit.declarations.filterIsInstance<Namespace>()) {
                                ns.declarationEdges.removeIf { it.end == recordDeclaration }
                            }
                        }
                        continue
                    }
                    for (method in recordDeclaration.methods.toList()) {
                        if (method.name.localName in IMPLICITLY_CALLED_METHODS || method.overrides.isNotEmpty()) {
                            continue    //methods that are sometimes not visited by the AI but could still be called implicitly
                            //this is only a last resort as methods called inside these methods may still incorrectly be detected as dead code
                        }
                        if (checkIfCompletelyDead(method, visitedLinesRecorder) && removeDeadCode) {
                            recordDeclaration.methodEdges.removeIf { it.end == method }
                        }
                    }
                    //inner classes
                    for (innerClass in recordDeclaration.records.toList()) {
                        if (checkIfCompletelyDead(innerClass, visitedLinesRecorder) && removeDeadCode) {
                            recordDeclaration.recordEdges.removeIf { it.end == innerClass }
                            innerClass.disconnectFromGraph()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            log.error("Error while detecting dead classes and methods", e)
        }
        deadLinesCallback!!.accept(visitedLinesRecorder.deadLinesCount)
        deadCountCallback!!.accept(visitedLinesRecorder.deadCodeCount)
    }

    fun checkIfCompletelyDead(node: Node, visitedLinesRecorder: VisitedLinesRecorder): Boolean {
        val fileName: URI = node.location?.artifactLocation?.uri ?: URI.create("unknown")
        val startLine: Int = node.location?.region?.startLine ?: -1
        val endLine: Int = node.location?.region?.endLine ?: -1
        val completelyDead: Boolean = visitedLinesRecorder.checkIfCompletelyDead(fileName, startLine, endLine)
        if (completelyDead) {
            visitedLinesRecorder.recordDetectedDeadLines(fileName, startLine, endLine)
        }
        return completelyDead
    }

    companion object AiPassCompanion {
        private val IMPLICITLY_CALLED_METHODS = setOf("toString", "equals", "hashCode", "compareTo", "compare", "run", "call", "iterator",
            "close", "accept", "apply", "test", "get", "clone", "finalize")
        var removeDeadCode: Boolean = true
        var continueOnError: Boolean = false
        var deadLinesCallback: Consumer<Int>? = null
        var deadCountCallback: Consumer<Int>? = null
    }

}

/**
 * Enumeration of different representations for integers.
 */
enum class IntAiType {
    INTERVALS,
    DEFAULT,
    SET,
}

/**
 * Enumeration of different representations for floating-point numbers.
 */
enum class FloatAiType {
    SET,
    DEFAULT,
}

/**
 * Enumeration of different representations for strings.
 */
enum class StringAiType {
    CHAR_INCLUSION,
    REGEX,
    DEFAULT,
}

/**
 * Enumeration of different representations for characters.
 */
enum class CharAiType {
    SET,
    DEFAULT,
}

/**
 * Enumeration of different representations for arrays.
 */
enum class ArrayAiType {
    LENGTH,
    DEFAULT,
}
