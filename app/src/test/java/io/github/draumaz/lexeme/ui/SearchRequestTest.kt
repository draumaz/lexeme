package io.github.draumaz.lexeme.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchRequestTest {
    @Test
    fun flattensSharedWhitespaceToASingleLine() {
        assertEquals("hello cruel world", sharedSearchQuery("  hello\n\tcruel   world  "))
    }

    @Test
    fun preservesSearchPunctuation() {
        assertEquals("e.g. well-known", sharedSearchQuery("e.g.  well-known"))
    }

    @Test
    fun rejectsBlankShares() {
        assertNull(sharedSearchQuery(" \n\t "))
        assertNull(sharedSearchQuery(""))
    }
}
