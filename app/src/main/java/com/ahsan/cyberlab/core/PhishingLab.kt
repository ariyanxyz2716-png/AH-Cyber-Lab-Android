package com.ahsan.cyberlab.core

/**
 * Phishing Lab — fictional, local-only training.
 *
 * RULES (enforced by design):
 * - All templates use .example / .example-train domains that cannot resolve.
 * - Dummy credentials are accepted, shown once as "received", then immediately
 *   discarded: the reference is nulled, nothing is stored, logged or sent.
 * - No network call is ever made from this lab.
 */
object PhishingLab {

    data class PhishingTemplate(
        val id: String,
        val brand: String,          // fictional brand
        val title: String,
        val sender: String,
        val subject: String,
        val body: String,
        val fakeUrl: String,
        val redFlags: List<String>
    )

    val templates: List<PhishingTemplate> = listOf(
        PhishingTemplate(
            id = "bank",
            brand = "Fictional National Bank",
            title = "Your account will be suspended",
            sender = "security@national-bank-verify.example-train.tk",
            subject = "URGENT: Verify your account within 24 hours",
            body = "Dear customer, unusual activity was detected on your account. " +
                "Click the link below and sign in immediately, otherwise your account " +
                "will be closed within 24 hours.",
            fakeUrl = "http://national-bank-secure-verify.example-train.tk/login",
            redFlags = listOf(
                "Sender domain is .tk and does not match the real bank",
                "Creates false urgency (24 hours)",
                "Asks you to sign in through a link instead of the official app",
                "Generic greeting — no name or account number"
            )
        ),
        PhishingTemplate(
            id = "delivery",
            brand = "Fictional Parcel Service",
            title = "Your parcel could not be delivered",
            sender = "parcel@delivery-track-pay.example-train.xyz",
            subject = "Parcel held — pay a small fee to release it",
            body = "Your parcel is held at the depot. Pay a small delivery fee now " +
                "using the link below or the parcel will be returned.",
            fakeUrl = "https://parcel-fee-pay.example-train.xyz/release?id=88412",
            redFlags = listOf(
                "Delivery services never ask for a fee by SMS/email link",
                "Suspicious .xyz domain",
                "Link asks for card details to 'release' a parcel"
            )
        ),
        PhishingTemplate(
            id = "social",
            brand = "Fictional Social Network",
            title = "Someone logged in to your account",
            sender = "alert@social-secure-check.example-train.ml",
            subject = "New login from an unknown device",
            body = "We detected a login from a new device. If this was not you, " +
                "verify your identity now to secure your account.",
            fakeUrl = "http://social-secure-check.example-train.ml/verify",
            redFlags = listOf(
                "Sender domain is .ml and misspells the brand",
                "Link leads to a login page that is not the official domain",
                "Uses fear to make you click quickly"
            )
        ),
        PhishingTemplate(
            id = "prize",
            brand = "Fictional Prize Draw",
            title = "You have won a prize!",
            sender = "winner@prize-claim-now.example-train.top",
            subject = "Congratulations! Claim your prize today",
            body = "You have been selected as a winner. Claim your prize now by " +
                "confirming your details and paying a small processing fee.",
            fakeUrl = "https://you-won-prize.example-train.top/claim?winner=1",
            redFlags = listOf(
                "You never entered any draw",
                "A 'free' prize that asks for a fee is always a scam",
                "Suspicious .top domain, urgency to claim 'today'"
            )
        )
    )

    data class FormAnalysis(
        val indicators: List<String>,
        val score: Int,          // 0..100 suspiciousness
        val verdict: String
    )

    /**
     * Analyses a login-form description (URL + field list the user reports).
     * Pure local heuristic — nothing is fetched.
     */
    fun analyzeForm(url: String, hasPasswordField: Boolean, asksForOtp: Boolean, asksForCard: Boolean, hasHttps: Boolean): FormAnalysis {
        val indicators = mutableListOf<String>()
        var score = 0
        val urlReport = UrlAnalyzer.analyze(url)
        score += urlReport.score / 2
        indicators += urlReport.indicators.filter { it.severity != UrlAnalyzer.Severity.LOW }.map { it.message }
        if (!hasHttps) { indicators += "Login form is not served over HTTPS."; score += 20 }
        if (asksForOtp) { indicators += "Form asks for a one-time password — a classic credential-harvesting step."; score += 15 }
        if (asksForCard) { indicators += "Form asks for card details on a login page — a major red flag."; score += 25 }
        if (hasPasswordField && !hasHttps) { indicators += "Password would be sent in clear text."; score += 10 }
        val final = score.coerceIn(0, 100)
        val verdict = when {
            final >= 60 -> "HIGH RISK — almost certainly a phishing page. Do not enter real credentials."
            final >= 30 -> "SUSPICIOUS — several phishing indicators. Verify the domain independently."
            else -> "LOW RISK by structure — still verify the sender and domain before trusting it."
        }
        return FormAnalysis(indicators, final, verdict)
    }

    /** Educational walkthrough steps for a template. */
    fun walkthrough(template: PhishingTemplate): List<String> = listOf(
        "1. The message arrives: '${template.subject}' from ${template.sender}.",
        "2. Check the sender domain — it is not the brand's real domain.",
        "3. The message creates urgency or fear so you act without thinking.",
        "4. The link points to ${template.fakeUrl} — a look-alike domain.",
        "5. The fake login page copies the real brand's design to earn trust.",
        "6. Anything typed in would go to the attacker — in this lab it is discarded instantly.",
        "7. Safe response: do not click, do not reply. Open the official app or type the real address yourself.",
        "8. Report the message as phishing in your email/SMS app."
    )

    /**
     * Simulates submitting dummy credentials to a fictional local page.
     * The credentials are held only in this local variable and are nulled
     * immediately; the function returns only a confirmation, never the values.
     */
    fun submitDummyCredentials(templateId: String, username: String, password: String): String {
        var user: String? = username
        var pass: String? = password
        // Simulate the page "receiving" them, then discard immediately.
        val template = templates.firstOrNull { it.id == templateId }
        val brand = template?.brand ?: "unknown template"
        user = null
        pass = null
        check(user == null && pass == null) { "Credentials were not discarded" }
        return "Training login to '$brand' received and immediately discarded. " +
            "Nothing was stored, logged or transmitted. This was a simulation only."
    }
}
