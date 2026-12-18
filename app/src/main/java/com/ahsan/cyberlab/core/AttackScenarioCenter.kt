package com.ahsan.cyberlab.core

/**
 * Attack Scenario Center — interactive, scripted training scenarios.
 * All scenarios are fictional simulations with synthetic events.
 */
object AttackScenarioCenter {

    data class LifecycleStep(val phase: String, val title: String, val description: String)

    data class Scenario(
        val id: String,
        val title: String,
        val description: String,
        val lifecycle: List<LifecycleStep>,
        val defensiveResponse: List<String>,
        val keyLesson: String
    )

    val scenarios: List<Scenario> = listOf(
        Scenario(
            id = "credential-theft",
            title = "Credential Theft",
            description = "A fake bank login page steals a user's password, then the attacker logs in from another country.",
            lifecycle = listOf(
                LifecycleStep("1. Recon", "Attacker studies the bank", "Copies the bank's logo, colours and login-page layout."),
                LifecycleStep("2. Delivery", "Phishing email sent", "An urgent 'verify your account' email carries a look-alike link."),
                LifecycleStep("3. Exploitation", "Victim signs in", "The fake page looks real; the victim types their real password."),
                LifecycleStep("4. Theft", "Credentials captured", "The password is sent to the attacker (simulated — discarded here)."),
                LifecycleStep("5. Abuse", "Account drained", "Attacker logs in and moves money before the victim notices.")
            ),
            defensiveResponse = listOf(
                "Never sign in through an email link — open the official app yourself.",
                "Turn on two-factor authentication (app-based, not SMS where possible).",
                "Use a password manager so a fake domain cannot receive your real password.",
                "If you entered credentials, change the password immediately from a clean device."
            ),
            keyLesson = "A password alone is not enough. 2FA and checking the domain stop most credential theft."
        ),
        Scenario(
            id = "ransomware",
            title = "Ransomware Infection",
            description = "A disguised attachment encrypts a user's files and demands payment.",
            lifecycle = listOf(
                LifecycleStep("1. Delivery", "Malicious attachment", "An 'invoice.pdf.exe' arrives by email (simulated)."),
                LifecycleStep("2. Execution", "User opens the file", "The program runs and hides itself."),
                LifecycleStep("3. Encryption", "Files locked", "Documents and photos are encrypted within minutes."),
                LifecycleStep("4. Extortion", "Ransom note appears", "Payment is demanded in cryptocurrency."),
                LifecycleStep("5. Impact", "Work stops", "Without backups, the files are effectively lost.")
            ),
            defensiveResponse = listOf(
                "Disconnect the device from the network immediately.",
                "Do not pay — payment does not guarantee recovery and funds crime.",
                "Restore from a clean, offline backup.",
                "Keep backups offline and test them regularly."
            ),
            keyLesson = "Backups are the only reliable defence against ransomware. Paying rarely helps."
        ),
        Scenario(
            id = "spyware",
            title = "Spyware Detection",
            description = "A free app quietly reads the clipboard, takes screenshots and uploads them.",
            lifecycle = listOf(
                LifecycleStep("1. Install", "Free app from an unofficial store", "The app asks for far more permissions than it needs."),
                LifecycleStep("2. Collection", "Silent surveillance", "Clipboard, screenshots and location are collected (simulated)."),
                LifecycleStep("3. Exfiltration", "Data uploaded", "Collected data is sent to an unknown server (simulated)."),
                LifecycleStep("4. Discovery", "Battery and data spike", "The user notices unusual battery drain and data use.")
            ),
            defensiveResponse = listOf(
                "Install apps only from official stores and check permissions.",
                "Remove apps you do not recognise; revoke unnecessary permissions.",
                "Check battery and data usage for apps running in the background.",
                "Change passwords that may have been copied from the clipboard."
            ),
            keyLesson = "Free apps that demand broad permissions are often the product — you are."
        ),
        Scenario(
            id = "malicious-attachment",
            title = "Malicious Attachment",
            description = "A document with a hidden macro tries to download a payload when opened.",
            lifecycle = listOf(
                LifecycleStep("1. Delivery", "Email with attachment", "A 'salary-sheet.doc' arrives from an unknown sender."),
                LifecycleStep("2. Trick", "Enable macros?", "The document asks you to 'enable content' to view it."),
                LifecycleStep("3. Download", "Hidden payload", "The macro tries to download a program (blocked in this lab)."),
                LifecycleStep("4. Control", "Backdoor installed", "The payload would give the attacker remote access (simulated).")
            ),
            defensiveResponse = listOf(
                "Never enable macros in documents from unknown senders.",
                "Open unexpected attachments only after verifying with the sender by another channel.",
                "Keep office software and antivirus updated.",
                "Report the email as phishing."
            ),
            keyLesson = "'Enable content' is the attacker's favourite button. Never press it for strangers."
        )
    )
}
