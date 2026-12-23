package jp.co.yumemi.codecheck.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RepositoryIdTest {
    @Test
    fun repositoryIdHoldsUnderlyingLongValue() {
        val id = RepositoryId(123456789L)
        assertEquals(123456789L, id.value)
        assertEquals(RepositoryId(123456789L), id)
        assertNotEquals(RepositoryId(987654321L), id)
    }
}
