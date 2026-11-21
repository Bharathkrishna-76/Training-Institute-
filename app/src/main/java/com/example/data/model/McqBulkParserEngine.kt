package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class ParsedMcq(
  val questionText: String,
  val options: List<String>,
  val correctOptionIndex: Int,
  val originalIndex: Int = 0,
)

data class McqParseResult(
  val questions: List<ParsedMcq>,
  val skippedErrors: List<String>,
  val formatDetected: String,
)

object McqBulkParserEngine {

  const val SAMPLE_CSV: String = """Question,Option A,Option B,Option C,Option D,Answer
What is the primary language for modern Android development?,Java,Kotlin,Swift,Dart,B
Which data structure uses Last-In First-Out (LIFO) order?,Queue,Stack,Linked List,Binary Tree,B
What is the HTTP status code for Successful request?,200,404,500,301,A
Which memory space stores local function variables in Java/Kotlin?,Heap,Stack,PermGen,Native,B"""

  const val SAMPLE_TEXT: String = """1. Which data structure operates on LIFO principle?
A) Queue
B) Stack
C) Linked List
D) Hash Map
Answer: B

2. What is the time complexity of searching in a balanced BST?
A) O(1)
B) O(n)
C) O(log n)
D) O(n log n)
Answer: C

3. Which keyword in Kotlin defines a read-only variable?
A) var
B) val
C) const
D) let
Answer: B"""

  const val SAMPLE_JSON: String = """[
  {
    "question": "What is the capital of France?",
    "options": ["Berlin", "Madrid", "Paris", "Rome"],
    "answer": "C"
  },
  {
    "question": "Which planet is known as the Red Planet?",
    "options": ["Venus", "Mars", "Jupiter", "Saturn"],
    "answer": 1
  }
]"""

  /**
   * Automatically detects the format (JSON, CSV/TSV, or Numbered Text)
   * and parses into validated [ParsedMcq] items.
   */
  fun parse(rawInput: String): McqParseResult {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) {
      return McqParseResult(emptyList(), listOf("Input text or file is empty."), "Empty")
    }

    // 1. Try JSON Array if it starts with '['
    if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
      val jsonResult = parseJson(trimmed)
      if (jsonResult.questions.isNotEmpty() || jsonResult.skippedErrors.isNotEmpty()) {
        return jsonResult
      }
    }

    // 2. Try Standard Numbered / Block Text Format
    val textResult = parseBlockText(trimmed)
    if (textResult.questions.isNotEmpty()) {
      return textResult
    }

    // 3. Try CSV / Delimited Format
    val csvResult = parseCsv(trimmed)
    if (csvResult.questions.isNotEmpty()) {
      return csvResult
    }

    // If both failed, return whichever had the most informative errors
    return if (textResult.skippedErrors.size >= csvResult.skippedErrors.size && textResult.skippedErrors.isNotEmpty()) {
      textResult
    } else if (csvResult.skippedErrors.isNotEmpty()) {
      csvResult
    } else {
      McqParseResult(
        emptyList(),
        listOf("Could not parse any valid MCQs. Please check the sample format guide."),
        "Unknown",
      )
    }
  }

  // --- JSON PARSER ---
  private fun parseJson(jsonString: String): McqParseResult {
    val questions = mutableListOf<ParsedMcq>()
    val errors = mutableListOf<String>()

    try {
      val array = JSONArray(jsonString)
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i)
        if (obj == null) {
          errors.add("Item #${i + 1}: Not a valid JSON object.")
          continue
        }
        val qText = obj.optString("question", "").trim()
        val optsArray = obj.optJSONArray("options")
        val opts = mutableListOf<String>()
        if (optsArray != null) {
          for (j in 0 until optsArray.length()) {
            opts.add(optsArray.optString(j, "").trim())
          }
        }
        val rawAns = obj.opt("answer")?.toString()?.trim().orEmpty()
        val ansIdx = resolveAnswerIndex(rawAns, opts)

        val err = ExamValidationEngine.validateNewQuestion(qText, opts, ansIdx)
        if (err == null) {
          questions.add(ParsedMcq(qText, opts, ansIdx, i + 1))
        } else {
          errors.add("Item #${i + 1} ('${qText.take(30)}'): $err")
        }
      }
      return McqParseResult(questions, errors, "JSON")
    } catch (e: Exception) {
      return McqParseResult(emptyList(), listOf("JSON syntax error: ${e.message}"), "JSON")
    }
  }

  // --- STANDARD NUMBERED / TEXT PARSER ---
  /**
   * Parses questions written in standard human exam format:
   * 1. Question?
   * A) ...
   * B) ...
   * C) ...
   * D) ...
   * Answer: B
   */
  private fun parseBlockText(text: String): McqParseResult {
    val questions = mutableListOf<ParsedMcq>()
    val errors = mutableListOf<String>()

    // Split text into question blocks by double newline or question number pattern
    val lines = text.lines()
    val blocks = mutableListOf<List<String>>()
    var currentBlock = mutableListOf<String>()

    val questionHeaderRegex = Regex("^(?:Q(?:uestion)?\\s*\\d*[:.]?|\\d+[:.)])\\s+", RegexOption.IGNORE_CASE)

    for (line in lines) {
      val trimmedLine = line.trim()
      if (trimmedLine.isBlank()) {
        if (currentBlock.isNotEmpty()) {
          // Check if current block has an answer or 4 options before splitting
          val hasAnswerLine = currentBlock.any { isAnswerLine(it) }
          if (hasAnswerLine) {
            blocks.add(currentBlock)
            currentBlock = mutableListOf()
          }
        }
      } else {
        if (questionHeaderRegex.containsMatchIn(trimmedLine) && currentBlock.any { isAnswerLine(it) }) {
          blocks.add(currentBlock)
          currentBlock = mutableListOf(trimmedLine)
        } else {
          currentBlock.add(trimmedLine)
        }
      }
    }
    if (currentBlock.isNotEmpty()) {
      blocks.add(currentBlock)
    }

    var questionCounter = 0
    for (block in blocks) {
      questionCounter++
      val qTextBuilder = StringBuilder()
      val optionsMap = mutableMapOf<Int, String>()
      var correctIndex = -1

      val optRegex = Regex("^(?:[\\(\\[]?([A-Da-d1-4])[\\)\\]\\.:])\\s*(.+)$")

      for (rawLine in block) {
        val line = rawLine.trim()
        val optMatch = optRegex.find(line)
        val ansMatch = findAnswerInLine(line)

        if (ansMatch != null) {
          correctIndex = ansMatch
        } else if (optMatch != null) {
          val label = optMatch.groupValues[1].uppercase()
          val optText = optMatch.groupValues[2].trim()
          val optIdx = when (label) {
            "A", "1" -> 0
            "B", "2" -> 1
            "C", "3" -> 2
            "D", "4" -> 3
            else -> -1
          }
          if (optIdx in 0..3) {
            optionsMap[optIdx] = optText
          }
        } else if (optionsMap.isEmpty() && correctIndex == -1) {
          val cleanQ = line.replace(questionHeaderRegex, "").trim()
          if (cleanQ.isNotBlank()) {
            if (qTextBuilder.isNotEmpty()) qTextBuilder.append(" ")
            qTextBuilder.append(cleanQ)
          }
        }
      }

      val fullQText = qTextBuilder.toString().trim()
      val optsList = listOfNotNull(
        optionsMap[0],
        optionsMap[1],
        optionsMap[2],
        optionsMap[3],
      )

      if (fullQText.isBlank() && optsList.isEmpty()) {
        continue
      }

      if (optsList.size == 4) {
        val err = ExamValidationEngine.validateNewQuestion(fullQText, optsList, correctIndex)
        if (err == null) {
          questions.add(ParsedMcq(fullQText, optsList, correctIndex, questionCounter))
        } else {
          errors.add("Question #$questionCounter ('${fullQText.take(30)}'): $err")
        }
      } else {
        if (fullQText.isNotBlank()) {
          errors.add("Question #$questionCounter ('${fullQText.take(30)}'): Found ${optsList.size}/4 options (A–D required).")
        }
      }
    }

    return McqParseResult(questions, errors, "Numbered Text / Exam")
  }

  // --- CSV / TSV PARSER ---
  private fun parseCsv(text: String): McqParseResult {
    val questions = mutableListOf<ParsedMcq>()
    val errors = mutableListOf<String>()

    val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (lines.isEmpty()) {
      return McqParseResult(emptyList(), listOf("No non-empty lines found."), "CSV")
    }

    val delimiter = if (lines.first().contains("\t")) '\t' else if (lines.first().contains(";")) ';' else ','

    var rowNumber = 0
    for (line in lines) {
      rowNumber++
      val tokens = splitCsvLine(line, delimiter)
      if (tokens.size < 6) {
        // Skip header if first row has header names
        if (rowNumber == 1 && tokens.any { it.equals("question", ignoreCase = true) || it.equals("answer", ignoreCase = true) }) {
          continue
        }
        errors.add("Row #$rowNumber: Expected at least 6 columns (Question, A, B, C, D, Answer) but found ${tokens.size}.")
        continue
      }

      // If first row looks like a header (e.g. "Question", "Option A", ...), skip
      if (rowNumber == 1 && (tokens[0].equals("question", ignoreCase = true) || tokens[1].contains("option", ignoreCase = true))) {
        continue
      }

      val qText = tokens[0].trim()
      val opts = listOf(tokens[1].trim(), tokens[2].trim(), tokens[3].trim(), tokens[4].trim())
      val rawAns = tokens[5].trim()
      val ansIdx = resolveAnswerIndex(rawAns, opts)

      val err = ExamValidationEngine.validateNewQuestion(qText, opts, ansIdx)
      if (err == null) {
        questions.add(ParsedMcq(qText, opts, ansIdx, rowNumber))
      } else {
        errors.add("Row #$rowNumber ('${qText.take(30)}'): $err")
      }
    }

    return McqParseResult(questions, errors, if (delimiter == '\t') "TSV" else "CSV")
  }

  private fun isAnswerLine(line: String): Boolean {
    val lower = line.lowercase()
    return lower.startsWith("ans") ||
      lower.startsWith("correct") ||
      lower.startsWith("key") ||
      lower.contains("answer:")
  }

  private fun findAnswerInLine(line: String): Int? {
    val lower = line.lowercase()
    if (!isAnswerLine(line)) return null

    val ansPart = line.substringAfter(":").ifBlank {
      line.substringAfter("=")
    }.trim()

    val matchLetter = Regex("^[\\(\\[]?([A-Da-d1-4])[\\)\\]]?$").find(ansPart)
    if (matchLetter != null) {
      return when (matchLetter.groupValues[1].uppercase()) {
        "A", "1" -> 0
        "B", "2" -> 1
        "C", "3" -> 2
        "D", "4" -> 3
        else -> null
      }
    }

    // Try finding single isolated A, B, C, D in ansPart
    val isolatedMatch = Regex("\\b([A-Da-d])\\b").find(ansPart)
    if (isolatedMatch != null) {
      return when (isolatedMatch.groupValues[1].uppercase()) {
        "A" -> 0
        "B" -> 1
        "C" -> 2
        "D" -> 3
        else -> null
      }
    }
    return null
  }

  private fun resolveAnswerIndex(rawAns: String, options: List<String>): Int {
    val clean = rawAns.trim().replace(Regex("[\\(\\)\\[\\]]"), "")
    when (clean.uppercase()) {
      "A", "1" -> return 0
      "B", "2" -> return 1
      "C", "3" -> return 2
      "D", "4" -> return 3
      "0" -> return 0
    }
    // Check if the answer matches one of the option texts exactly
    val matchIdx = options.indexOfFirst { it.equals(rawAns, ignoreCase = true) }
    if (matchIdx in 0..3) return matchIdx

    return -1
  }

  /**
   * Splits a CSV line respecting quoted values containing delimiters.
   */
  private fun splitCsvLine(line: String, delimiter: Char): List<String> {
    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false

    var i = 0
    while (i < line.length) {
      val c = line[i]
      if (c == '"') {
        if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
          current.append('"')
          i++
        } else {
          inQuotes = !inQuotes
        }
      } else if (c == delimiter && !inQuotes) {
        tokens.add(current.toString().trim())
        current.clear()
      } else {
        current.append(c)
      }
      i++
    }
    tokens.add(current.toString().trim())
    return tokens
  }
}
