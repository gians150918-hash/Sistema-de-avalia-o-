package com.example

import com.example.data.model.BankQuestion
import com.example.data.model.QuestionCategory
import com.example.data.model.QuestionDuplicateDetector
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionDuplicateDetectorTest {

    @Test
    fun normalize_ignoresCaseAccentsPunctuationAndExtraSpaces() {
        val a = QuestionDuplicateDetector.normalize("  O que significa o Código 04?  ")
        val b = QuestionDuplicateDetector.normalize("o   que  significa o codigo 04")
        assertEquals(a, b)
    }

    @Test
    fun audit_detectsDuplicatePromptsAndAnswers_andKeepsOldestCopy() {
        val older = BankQuestion(
            id = "q_old",
            category = QuestionCategory.CODIGOS_OPERACIONAIS.name,
            prompt = "O que significa o Código 04?",
            answer = "Alta intensidade.",
            createdAt = Timestamp(1000, 0),
        )
        val newerCopy = BankQuestion(
            id = "q_new",
            category = QuestionCategory.CODIGOS_OPERACIONAIS.name,
            prompt = "o que significa o codigo 04",
            answer = "Situação crítica.",
            createdAt = Timestamp(2000, 0),
        )
        val sameAnswerOtherPrompt = BankQuestion(
            id = "q_ans",
            category = QuestionCategory.REGRAS_DP.name,
            prompt = "Qual código indica prioridade máxima?",
            answer = "alta intensidade",
            createdAt = Timestamp(3000, 0),
        )
        val unique = BankQuestion(
            id = "q_ok",
            category = QuestionCategory.REGRAS_RP.name,
            prompt = "O que significa MetaGaming?",
            answer = "Usar informação externa no RP.",
            createdAt = Timestamp(4000, 0),
        )

        val audit = QuestionDuplicateDetector.audit(listOf(newerCopy, older, sameAnswerOtherPrompt, unique))
        assertEquals(setOf("q_old", "q_new"), audit.duplicatePromptIds)
        assertEquals(listOf("q_new"), audit.redundantPromptCopyIds)
        assertEquals(setOf("q_old", "q_ans"), audit.duplicateAnswerIds)
        assertTrue(audit.hasAnyDuplicates)
    }

    @Test
    fun findPromptAndAnswerMatches_excludeEditedQuestionId() {
        val existing = listOf(
            BankQuestion(
                id = "q_1",
                category = QuestionCategory.INFRACOES.name,
                prompt = "Qual a infração 1.12?",
                answer = "Ataque a policial.",
            )
        )

        assertNotNull(QuestionDuplicateDetector.findPromptMatch("qual a infracao 1.12", existing, excludeQuestionId = null))
        assertNull(QuestionDuplicateDetector.findPromptMatch("qual a infracao 1.12", existing, excludeQuestionId = "q_1"))
        assertNotNull(QuestionDuplicateDetector.findAnswerMatch("  ataque a policial ", existing, excludeQuestionId = null))
    }

    @Test
    fun previewBulkImport_countsNewVsRepeatedAgainstBankAndWithinBatch() {
        val existing = listOf(
            BankQuestion(
                id = "q_1",
                category = QuestionCategory.CODIGOS_OPERACIONAIS.name,
                prompt = "O que significa o Código 04?",
                answer = "Alta intensidade.",
            )
        )
        val raw = """
            O que significa o codigo 04 | Alta intensidade.
            O que significa QAP? | Na escuta.
            O que significa QAP | Atento no rádio.
            O que significa QTH? | Localização exata.
        """.trimIndent()

        val preview = QuestionDuplicateDetector.previewBulkImport(raw, existing)
        assertEquals(4, preview.totalParsed)
        assertEquals(2, preview.uniqueNewCount)
        assertEquals(2, preview.duplicateCount)
    }
}
