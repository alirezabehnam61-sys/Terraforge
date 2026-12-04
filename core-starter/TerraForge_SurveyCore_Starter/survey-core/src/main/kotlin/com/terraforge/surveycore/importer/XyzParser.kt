package com.terraforge.surveycore.importer

import com.terraforge.surveycore.model.PointRecord
import com.terraforge.surveycore.model.SurveyPoint

/** Strict XYZ/XYZD text parser. XYZD means E,N,Z,code in this first slice. */
object XyzParser {
    fun parse(text: String, options: XyzImportOptions = XyzImportOptions()): XyzImportResult {
        val lines = text.removePrefix("\uFEFF").lineSequence().toList()
        val nonBlank = lines.withIndex().filter { it.value.isNotBlank() }
        if (nonBlank.isEmpty()) return XyzImportResult(emptyList(), emptyList(), emptyList(), false)

        val first = nonBlank.first()
        val delimiter = resolveDelimiter(first.value, options.delimiter)
        val hasHeader = when (options.headerMode) {
            HeaderMode.PRESENT -> true
            HeaderMode.ABSENT -> false
            HeaderMode.AUTO -> looksLikeHeader(split(first.value, delimiter))
        }

        val accepted = mutableListOf<PointRecord>()
        val rejected = mutableListOf<ImportIssue>()
        val warnings = mutableListOf<ImportWarning>()
        val seenCoordinates = HashMap<Triple<Double, Double, Double>, Int>()
        var generatedNumber = options.firstPointNumber

        for ((zeroIndex, raw) in lines.withIndex()) {
            val lineNo = zeroIndex + 1
            if (raw.isBlank()) continue
            if (hasHeader && lineNo == first.index + 1) continue
            val fields = split(raw, delimiter).map { it.trim().trim('\u0000') }
            val required = if (options.layout == XyzLayout.XYZ) 3 else 4
            if (fields.size < required) {
                rejected += ImportIssue(lineNo, raw, "Expected at least $required fields; found ${fields.size}.")
                continue
            }
            val numeric = fields.take(3).map { parseNumber(it, options.decimalSeparator) }
            if (numeric.any { it == null }) {
                rejected += ImportIssue(lineNo, raw, "Easting, northing and elevation must be valid finite numbers using the selected decimal separator.")
                continue
            }
            val e = numeric[0]!!
            val n = numeric[1]!!
            val z = numeric[2]!!
            val code = if (options.layout == XyzLayout.XYZ_CODE) fields.getOrNull(3)?.takeIf { it.isNotBlank() } else null
            if (options.layout == XyzLayout.XYZ_CODE && code == null) {
                rejected += ImportIssue(lineNo, raw, "Point code is empty for XYZD layout.")
                continue
            }
            val point = SurveyPoint(
                pointNumber = generatedNumber.toString(),
                easting = e,
                northing = n,
                elevation = z,
                code = code,
                sourceLine = lineNo,
                originalRow = raw,
            )
            val key = Triple(e, n, z)
            val priorLine = seenCoordinates.putIfAbsent(key, lineNo)
            if (priorLine != null) warnings += ImportWarning(lineNo, "Exact duplicate XYZ coordinate of line $priorLine; retained without alteration.")
            accepted += PointRecord(point)
            generatedNumber++
        }
        return XyzImportResult(accepted, rejected, warnings, hasHeader)
    }

    private fun resolveDelimiter(line: String, requested: FieldDelimiter): FieldDelimiter {
        if (requested != FieldDelimiter.AUTO) return requested
        return when {
            '\t' in line -> FieldDelimiter.TAB
            ';' in line -> FieldDelimiter.SEMICOLON
            ',' in line -> FieldDelimiter.COMMA
            else -> FieldDelimiter.WHITESPACE
        }
    }

    private fun split(line: String, delimiter: FieldDelimiter): List<String> = when (delimiter) {
        FieldDelimiter.COMMA -> line.split(',')
        FieldDelimiter.SEMICOLON -> line.split(';')
        FieldDelimiter.TAB -> line.split('\t')
        FieldDelimiter.WHITESPACE -> line.trim().split(Regex("\\s+"))
        FieldDelimiter.AUTO -> error("AUTO delimiter must be resolved before splitting")
    }

    private fun looksLikeHeader(fields: List<String>): Boolean {
        val firstThree = fields.take(3).map { it.trim().lowercase().replace("_", "") }
        val east = setOf("e", "x", "easting", "east", "xcoord", "xcoordinate")
        val north = setOf("n", "y", "northing", "north", "ycoord", "ycoordinate")
        val elev = setOf("z", "elev", "elevation", "height", "rl")
        return firstThree.size == 3 && firstThree[0] in east && firstThree[1] in north && firstThree[2] in elev
    }

    private fun parseNumber(value: String, decimal: DecimalSeparator): Double? {
        if (value.isBlank()) return null
        val normalized = when (decimal) {
            DecimalSeparator.DOT -> value
            DecimalSeparator.COMMA -> value.replace(',', '.')
        }
        // Reject thousands separators and locale-ambiguous values rather than silently reinterpret them.
        if (decimal == DecimalSeparator.DOT && ',' in normalized) return null
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
