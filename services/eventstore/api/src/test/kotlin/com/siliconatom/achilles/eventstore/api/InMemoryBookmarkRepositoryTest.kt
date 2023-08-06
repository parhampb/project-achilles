package com.siliconatom.achilles.eventstore.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class InMemoryBookmarkRepositoryTest {

    private lateinit var repository: InMemoryBookmarkRepository
    private val processName = "processName"

    @BeforeEach
    fun setup() {
        repository = InMemoryBookmarkRepository()
    }

    @Test
    fun `given no bookmark, when getting bookmark, then return bookmark position 0`() {
        val bookmark = repository.load(processName)
        assertEquals(InMemoryBookmark(0), bookmark)
    }

    @Test
    fun `given bookmark, when save bookmark, then ensure saved`() {
        repository.save(processName, InMemoryBookmark(10))

        val bookmark = repository.load(processName)
        assertEquals(InMemoryBookmark(10), bookmark)
    }

}