package com.terraforge.android.survey

enum class PointFormat { XYZ, XYZD }
enum class PointDelimiter { COMMA, SEMICOLON, TAB, WHITESPACE }

data class SurveyPoint(
    val easting: Double,
    val northing: Double,
    val elevation: Double,
    val code: String? = null,
    val sourceLine: Int,
    /** Stable identity persisted with the point; independent of row order and coordinates. */
    val id: String = java.util.UUID.randomUUID().toString()
)
enum class ImportIssueType { INVALID_COLUMN_COUNT, INVALID_NUMBER, EMPTY_CODE, DUPLICATE_COORDINATE }
data class ImportIssue(val line: Int, val type: ImportIssueType, val message: String)
data class PointImportResult(val points: List<SurveyPoint>, val issues: List<ImportIssue>, val ignoredLines: Int) {
    val rejectedRows: Int get() = issues.count { it.type != ImportIssueType.DUPLICATE_COORDINATE }
    val warningCount: Int get() = issues.count { it.type == ImportIssueType.DUPLICATE_COORDINATE }
}

/** Strict parser: column order is E,N,Z[,Code]. Format and delimiter must be selected explicitly. */
object PointFileParser {
    fun parse(content: String, format: PointFormat, delimiter: PointDelimiter): PointImportResult {
        val points = mutableListOf<SurveyPoint>()
        val issues = mutableListOf<ImportIssue>()
        val seen = mutableSetOf<Triple<Double, Double, Double>>()
        var ignored = 0
        content.lineSequence().forEachIndexed { index, raw ->
            val lineNo = index + 1
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) {
                ignored++; return@forEachIndexed
            }
            val fields = split(line, delimiter)
            val expected = if (format == PointFormat.XYZ) 3 else 4
            if (fields.size != expected) {
                issues += ImportIssue(lineNo, ImportIssueType.INVALID_COLUMN_COUNT,
                    "Expected $expected columns; found ${fields.size}.")
                return@forEachIndexed
            }
            val e = number(fields[0]); val n = number(fields[1]); val z = number(fields[2])
            if (e == null || n == null || z == null) {
                if (index == 0) ignored++ else issues += ImportIssue(lineNo, ImportIssueType.INVALID_NUMBER,
                    "Easting, Northing and Elevation must be finite numbers.")
                return@forEachIndexed
            }
            val code = if (format == PointFormat.XYZD) fields[3].trim() else null
            if (format == PointFormat.XYZD && code.isNullOrEmpty()) {
                issues += ImportIssue(lineNo, ImportIssueType.EMPTY_CODE, "Point code is empty.")
                return@forEachIndexed
            }
            val key = Triple(e, n, z)
            if (!seen.add(key)) issues += ImportIssue(lineNo, ImportIssueType.DUPLICATE_COORDINATE,
                "Duplicate E/N/Z coordinate; row retained for review.")
            points += SurveyPoint(e, n, z, code, lineNo)
        }
        return PointImportResult(points, issues, ignored)
    }
    private fun split(line: String, delimiter: PointDelimiter): List<String> = when (delimiter) {
        PointDelimiter.COMMA -> line.split(',').map(String::trim)
        PointDelimiter.SEMICOLON -> line.split(';').map(String::trim)
        PointDelimiter.TAB -> line.split('\t').map(String::trim)
        PointDelimiter.WHITESPACE -> line.trim().split(Regex("\\s+")).map(String::trim)
    }
    private fun number(value: String): Double? {
        val token = value.trim().replace(',', '.')
        if (token.isEmpty()) return null
        return token.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
