package com.example.data.model

sealed class EmailValidationResult {
  data object Empty : EmailValidationResult()
  data class Valid(val normalizedEmail: String) : EmailValidationResult()
  data class Invalid(
    val message: String,
    val suggestedEmail: String? = null,
  ) : EmailValidationResult()
}

/**
 * Pure-Kotlin strict email validator for Staff and Student onboarding.
 * Catches syntax errors, missing/invalid TLDs, internal spaces, invalid Gmail local parts,
 * common domain typos (with one-tap fix suggestions), and optional roster duplicates.
 */
object EmailValidator {

  private const val MAX_EMAIL_LENGTH = 150
  private const val MAX_LOCAL_LENGTH = 64
  private const val MAX_DOMAIN_LENGTH = 253

  private val EDGE_INVISIBLE_REGEX = Regex("^[\\s\\u00A0\\u200B-\\u200D\\uFEFF]+|[\\s\\u00A0\\u200B-\\u200D\\uFEFF]+$")
  private val ANY_WHITESPACE_REGEX = Regex("[\\s\\u00A0\\u200B-\\u200D\\uFEFF]")
  private val LOCAL_PART_REGEX = Regex("^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+$")
  private val GMAIL_LOCAL_PART_REGEX = Regex("^[a-z0-9._+-]+$")
  private val DOMAIN_LABEL_REGEX = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
  private val TLD_REGEX = Regex("^[a-z]{2,24}$")

  private val COMMON_DOMAIN_TYPOS = mapOf(
    "gmial.com" to "gmail.com",
    "gamil.com" to "gmail.com",
    "gmal.com" to "gmail.com",
    "gmaill.com" to "gmail.com",
    "gmai.com" to "gmail.com",
    "gnail.com" to "gmail.com",
    "gimail.com" to "gmail.com",
    "gmaul.com" to "gmail.com",
    "gmail.co" to "gmail.com",
    "gmail.con" to "gmail.com",
    "gmail.cm" to "gmail.com",
    "gmail.om" to "gmail.com",
    "gmail.cim" to "gmail.com",
    "gmail.cpm" to "gmail.com",
    "gmail.comm" to "gmail.com",
    "gmail.com.com" to "gmail.com",
    "gmail.in" to "gmail.com",
    "yaho.com" to "yahoo.com",
    "yhoo.com" to "yahoo.com",
    "yahoo.con" to "yahoo.com",
    "yahoo.cm" to "yahoo.com",
    "hotmial.com" to "hotmail.com",
    "hotmal.com" to "hotmail.com",
    "hotmail.con" to "hotmail.com",
    "outlok.com" to "outlook.com",
    "outllok.com" to "outlook.com",
    "outlook.con" to "outlook.com",
    "icloud.con" to "icloud.com",
    "rediffmial.com" to "rediffmail.com",
  )

  const val SUPER_ADMIN_EMAIL = "echo.cloud76@gmail.com"
  val DEFAULT_RESERVED_EMAILS = setOf(SUPER_ADMIN_EMAIL)

  fun validate(
    rawInput: String,
    existingEmails: Set<String> = emptySet(),
    duplicateMessage: String = "This email ID is already registered",
    conflictingEmails: Set<String> = emptySet(),
    conflictMessage: String = "This email ID is already registered with another role",
    reservedEmails: Set<String> = DEFAULT_RESERVED_EMAILS,
    reservedMessage: String = "Super Admin email cannot be assigned as Staff or Student",
  ): EmailValidationResult {
    val trimmed = rawInput.replace(EDGE_INVISIBLE_REGEX, "")
    if (trimmed.isEmpty()) {
      return EmailValidationResult.Empty
    }

    if (ANY_WHITESPACE_REGEX.containsMatchIn(trimmed)) {
      return EmailValidationResult.Invalid("Email ID cannot contain spaces")
    }

    val email = trimmed.lowercase()
    if (email.length > MAX_EMAIL_LENGTH) {
      return EmailValidationResult.Invalid("Email ID is too long (max $MAX_EMAIL_LENGTH characters)")
    }

    val atIndex = email.indexOf('@')
    if (atIndex == -1) {
      return EmailValidationResult.Invalid("Include '@' and a domain (e.g. name@gmail.com)")
    }
    if (email.indexOf('@', startIndex = atIndex + 1) != -1) {
      return EmailValidationResult.Invalid("Email ID can contain only one '@'")
    }

    val localPart = email.substring(0, atIndex)
    val domainPart = email.substring(atIndex + 1)

    if (localPart.isEmpty()) {
      return EmailValidationResult.Invalid("Enter the username before '@'")
    }
    if (localPart.length > MAX_LOCAL_LENGTH) {
      return EmailValidationResult.Invalid("Username before '@' is too long")
    }
    if (localPart.startsWith('.') || localPart.endsWith('.') || localPart.contains("..")) {
      return EmailValidationResult.Invalid("Username cannot start/end with '.' or have consecutive dots")
    }
    if (!LOCAL_PART_REGEX.matches(localPart)) {
      return EmailValidationResult.Invalid("Username contains invalid characters")
    }

    if (domainPart.isEmpty()) {
      return EmailValidationResult.Invalid("Enter a domain after '@' (e.g. gmail.com)")
    }
    if (domainPart.length > MAX_DOMAIN_LENGTH || domainPart.length < 3) {
      return EmailValidationResult.Invalid("Enter a valid email domain (e.g. gmail.com)")
    }
    if (domainPart.startsWith('.') || domainPart.endsWith('.') || domainPart.contains("..")) {
      return EmailValidationResult.Invalid("Domain cannot start/end with '.' or have consecutive dots")
    }

    val labels = domainPart.split('.')
    if (labels.size < 2) {
      return EmailValidationResult.Invalid("Include a domain extension (e.g. .com, .edu, .in)")
    }
    for (label in labels) {
      if (!DOMAIN_LABEL_REGEX.matches(label)) {
        return EmailValidationResult.Invalid("Domain contains invalid characters or misplaced hyphens")
      }
    }

    val tld = labels.last()
    if (!TLD_REGEX.matches(tld)) {
      return EmailValidationResult.Invalid("Domain extension '.$tld' is not valid")
    }

    // Check common provider domain typos and provide a one-tap fix
    val correctedDomain = COMMON_DOMAIN_TYPOS[domainPart]
    if (correctedDomain != null) {
      val suggested = "$localPart@$correctedDomain"
      return EmailValidationResult.Invalid(
        message = "Did you mean $suggested?",
        suggestedEmail = suggested,
      )
    }

    // Gmail / Googlemail local-part rules
    if ((domainPart == "gmail.com" || domainPart == "googlemail.com") && !GMAIL_LOCAL_PART_REGEX.matches(localPart)) {
      return EmailValidationResult.Invalid("Gmail addresses can only use letters, numbers, dots, and '+'")
    }

    if (reservedEmails.isNotEmpty() && email in reservedEmails) {
      return EmailValidationResult.Invalid(reservedMessage)
    }

    if (conflictingEmails.isNotEmpty() && email in conflictingEmails) {
      return EmailValidationResult.Invalid(conflictMessage)
    }

    if (existingEmails.isNotEmpty() && email in existingEmails) {
      return EmailValidationResult.Invalid(duplicateMessage)
    }

    return EmailValidationResult.Valid(email)
  }

  fun isValidFormat(rawInput: String): Boolean =
    validate(rawInput, reservedEmails = emptySet()) is EmailValidationResult.Valid
}
