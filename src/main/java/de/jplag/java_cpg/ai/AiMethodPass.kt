package de.jplag.java_cpg.ai

import de.fraunhofer.aisec.cpg.TranslationContext
import de.fraunhofer.aisec.cpg.graph.declarations.Constructor
import de.fraunhofer.aisec.cpg.graph.declarations.Method
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit
import de.fraunhofer.aisec.cpg.graph.methods
import de.fraunhofer.aisec.cpg.graph.expressions.Construction
import de.fraunhofer.aisec.cpg.graph.types.FunctionType
import de.fraunhofer.aisec.cpg.graph.types.Type
import de.fraunhofer.aisec.cpg.passes.ProgramDependenceGraphPass
import de.fraunhofer.aisec.cpg.passes.TranslationUnitPass
import de.fraunhofer.aisec.cpg.passes.configuration.DependsOn
import de.jplag.java_cpg.ai.variables.values.IValue
import de.jplag.java_cpg.ai.variables.values.JavaObject
import de.jplag.java_cpg.ai.variables.values.Value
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
            if (method.hasBody() && method !is Constructor) {
                analyseMethod(method, visitedLinesRecorder)
            }
        }
        deadLinesCallback!!.accept(visitedLinesRecorder.deadLinesCount)
        deadCountCallback!!.accept(visitedLinesRecorder.deadCodeCount)
    }

    fun analyseMethod(method: Method, visitedLinesRecorder: VisitedLinesRecorder) {
        val abstractInterpretation = AbstractInterpretation(visitedLinesRecorder, removeDeadCode)
        AbstractInterpretation.setContinueOnError(continueOnError)
        abstractInterpretation.setMethodAnalysisMode()
        val recordName: String = method.recordDeclaration?.name?.toString() ?: "Main"
        val javaObject = JavaObject(
            de.jplag.java_cpg.ai.variables.Type(
                de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT,
                recordName
            )
        )
        abstractInterpretation.setupObject(javaObject, "this")

        val paramVars = ArrayList<IValue>()
        for (paramDecl in method.parameters) {
            val type: Type = paramDecl.type
            val cpgType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(type)
            var value: IValue
            if (cpgType == de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT)) {
                val constructExpression = Construction()
                constructExpression.name = paramDecl.name
                constructExpression.type = type
                value = AbstractInterpretation.createNewObject(constructExpression)
            } else {
                value = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(type))
            }
            paramVars.add(value)
        }
        runCatching {
            abstractInterpretation.runMethod(
                method.name.toString(), paramVars, method,
                de.jplag.java_cpg.ai.variables.Type.fromCpgType((method.type as FunctionType).returnTypes.first())
            )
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
