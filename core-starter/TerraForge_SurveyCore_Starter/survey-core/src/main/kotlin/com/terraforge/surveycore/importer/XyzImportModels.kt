package com.terraforge.surveycore.importer

import com.terraforge.surveycore.model.PointRecord

/** Import is deliberately explicit: the parser never guesses CRS, units, or axis order. */
enum class HeaderMode { AUTO, PRESENT, ABSENT }
enum class FieldDelimiter { AUTO, COMMA, SEMICOLON, TAB, WHITESPACE }
enum class DecimalSeparator { DOT, COMMA }
enum class XyzLayout { XYZ, XYZ_CODE }

data class XyzImportOptions(
    val headerMode: HeaderMode = HeaderMode.AUTO,
    val delimiter: FieldDelimiter = FieldDelimiter.AUTO,
    val decimalSeparator: DecimalSeparator = DecimalSeparator.DOT,
    val layout: XyzLayout = XyzLayout.XYZ,
    val firstPointNumber: Int = 1,
)

data class ImportIssue(val lineNumber: Int, val rawLine: String, val message: String)

data class ImportWarning(val lineNumber: Int, val message: String)

data class XyzImportResult(
    val accepted: List<PointRecord>,
    val rejected: List<ImportIssue>,
    val warnings: List<ImportWarning>,
    val headerSkipped: Boolean,
) {
    val acceptedCount: Int get() = accepted.size
    val rejectedCount: Int get() = rejected.size
}
