package com.example

import com.example.data.model.CandidateEvaluation
import com.example.data.model.EvaluationPersonnelLinker
import com.example.data.model.PersonnelMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluationPersonnelLinkerTest {

    @Test
    fun findLinkedPersonnel_matchesBySourceEvaluationIdAndNormalizedNameDivision() {
        val eval1 = CandidateEvaluation(
            id = "eval_1",
            candidateName = "ISIS KLAVAMUTI",
            division = "OP RAIO",
        )
        val eval2 = CandidateEvaluation(
            id = "eval_2",
            candidateName = "CARLOS SILVA",
            division = "OP ROTA",
        )

        val pLinkedBySource = PersonnelMember(
            id = "p_1",
            fullName = "OUTRO NOME",
            division = "OP RAIO",
            sourceEvaluationId = "eval_1",
        )
        val pLinkedByNameDiv = PersonnelMember(
            id = "p_2",
            fullName = "carlos silva",
            division = "op rota",
            sourceEvaluationId = null,
        )
        val pUnrelated = PersonnelMember(
            id = "p_3",
            fullName = "MARCOS COSTA",
            division = "OP RAIO",
            sourceEvaluationId = "eval_other",
        )

        val result = EvaluationPersonnelLinker.findLinkedPersonnel(
            evaluationsToDelete = listOf(eval1, eval2),
            personnel = listOf(pLinkedBySource, pLinkedByNameDiv, pUnrelated),
        )

        assertEquals(listOf("p_1", "p_2"), result.map { it.id })
    }

    @Test
    fun findLinkedPersonnel_returnsEmptyWhenNothingMatches() {
        val eval = CandidateEvaluation(
            id = "eval_99",
            candidateName = "JOÃO PEREIRA",
            division = "OP ROTA",
        )
        val other = PersonnelMember(
            id = "p_10",
            fullName = "JOÃO PEREIRA",
            division = "OP RAIO",
            sourceEvaluationId = "eval_50",
        )

        val result = EvaluationPersonnelLinker.findLinkedPersonnel(listOf(eval), listOf(other))
        assertTrue(result.isEmpty())
    }
}
