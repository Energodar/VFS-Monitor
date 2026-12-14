package com.energodar.vfsmonitor

import org.junit.Assert.assertEquals
import org.junit.Test

class InvitationDetectorTest {
    @Test
    fun vfsSenderAndAppointmentSubjectIsInvitation() {
        val result = InvitationDetector.classify(
            InvitationDetector.EmailSample(
                fromAddress = "appointments@vfsglobal.example",
                fromName = "VFS Global",
                subject = "Appointment Confirmation",
                body = "Your appointment details are available."
            )
        )

        assertEquals(InvitationDetector.Decision.INVITATION, result.decision)
    }

    @Test
    fun vfsSenderAndAppointmentSignalInBodyIsInvitation() {
        val result = InvitationDetector.classify(
            InvitationDetector.EmailSample(
                fromAddress = "notice@vfsglobal.example",
                subject = "Important information",
                body = "Please schedule your appointment at the visa application centre."
            )
        )

        assertEquals(InvitationDetector.Decision.INVITATION, result.decision)
    }

    @Test
    fun ordinaryVfsEmailNeedsReviewNotInvitation() {
        val result = InvitationDetector.classify(
            InvitationDetector.EmailSample(
                fromAddress = "info@vfsglobal.example",
                fromName = "VFS Global",
                subject = "Service information",
                body = "Thank you for contacting our support team."
            )
        )

        assertEquals(InvitationDetector.Decision.REVIEW, result.decision)
    }

    @Test
    fun unrelatedSenderMentioningVfsIsNotInvitation() {
        val result = InvitationDetector.classify(
            InvitationDetector.EmailSample(
                fromAddress = "offers@example.com",
                subject = "Special offer",
                body = "Learn more about VFS services."
            )
        )

        assertEquals(InvitationDetector.Decision.OTHER, result.decision)
    }

    @Test
    fun unrelatedEmailIsOther() {
        val result = InvitationDetector.classify(
            InvitationDetector.EmailSample(
                fromAddress = "friend@example.com",
                subject = "Hello",
                body = "How are you?"
            )
        )

        assertEquals(InvitationDetector.Decision.OTHER, result.decision)
    }

    @Test
    fun repeatedInvitationIsStillClassifiedAsInvitation() {
        val sample = InvitationDetector.EmailSample(
            fromAddress = "appointments@vfsglobal.example",
            fromName = "VFS Global",
            subject = "Appointment Confirmation",
            body = "Your appointment details are available."
        )

        val first = InvitationDetector.classify(sample)
        val repeated = InvitationDetector.classify(sample)

        assertEquals(InvitationDetector.Decision.INVITATION, first.decision)
        assertEquals(InvitationDetector.Decision.INVITATION, repeated.decision)
    }
}
