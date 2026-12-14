package com.energodar.vfsmonitor

/**
 * Conservative first-pass classifier for VFS appointment emails.
 *
 * It deliberately does not suppress duplicates. Every message passed to classify()
 * is classified independently; notification/deduplication policy is handled elsewhere.
 *
 * Sender patterns are provisional until verified against a genuine VFS email.
 */
object InvitationDetector {
    enum class Decision {
        INVITATION,
        OTHER,
        REVIEW
    }

    data class EmailSample(
        val fromAddress: String,
        val fromName: String = "",
        val subject: String = "",
        val body: String = ""
    )

    data class Classification(
        val decision: Decision,
        val reason: String
    )

    private val vfsSenderMarkers = listOf("vfsglobal", "vfs global")
    private val appointmentMarkers = listOf(
        "appointment",
        "appointment confirmation",
        "appointment letter",
        "schedule your appointment",
        "book your appointment",
        "visa application centre",
        "visa application center",
        "запись",
        "подтверждение записи",
        "назначение встречи"
    )

    fun classify(email: EmailSample): Classification {
        val sender = "${email.fromAddress} ${email.fromName}".lowercase()
        val subject = email.subject.lowercase()
        val body = email.body.lowercase()

        val senderLooksLikeVfs = vfsSenderMarkers.any(sender::contains)
        val subjectHasAppointmentSignal = appointmentMarkers.any(subject::contains)
        val bodyHasAppointmentSignal = appointmentMarkers.any(body::contains)

        if (senderLooksLikeVfs && (subjectHasAppointmentSignal || bodyHasAppointmentSignal)) {
            return Classification(
                Decision.INVITATION,
                "Отправитель похож на VFS, найден признак записи на приём."
            )
        }

        if (senderLooksLikeVfs || subject.contains("vfs") || body.contains("vfs")) {
            return Classification(
                Decision.REVIEW,
                "Есть признаки связи с VFS, но недостаточно данных для подтверждения приглашения."
            )
        }

        return Classification(
            Decision.OTHER,
            "Не обнаружены достаточные признаки письма VFS."
        )
    }
}
