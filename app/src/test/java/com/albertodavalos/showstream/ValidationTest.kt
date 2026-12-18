package com.albertodavalos.showstream

import com.albertodavalos.showstream.ui.registrationErrors
import com.albertodavalos.showstream.ui.validEmail
import org.junit.Assert.*
import org.junit.Test

class ValidationTest {
    private val address = "series+test@example.org"
    private val sample = "a".repeat(8)

    @Test fun acceptsTrimmedEmail() = assertTrue(validEmail("  $address "))
    @Test fun rejectsMalformedEmail() {
        listOf("", "a@", "a@b", "a..b@example.org", "@example.org", "a b@example.org")
            .forEach { assertFalse(it, validEmail(it)) }
    }

    @Test fun acceptsEightCharacters() {
        val result = registrationErrors(address, sample, sample)
        assertFalse(result.invalidEmail || result.shortPassword || result.mismatch)
    }

    @Test fun rejectsShortOrBlankPassword() {
        listOf("", " ".repeat(8), sample.take(7)).forEach {
            assertTrue(registrationErrors(address, it, it).shortPassword)
        }
    }

    @Test fun confirmationMustMatchExactly() {
        assertTrue(registrationErrors(address, sample, sample.uppercase()).mismatch)
        assertTrue(registrationErrors(address, sample, "").mismatch)
    }
}
