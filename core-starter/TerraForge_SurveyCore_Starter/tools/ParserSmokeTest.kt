import com.terraforge.surveycore.importer.*

fun main() {
    val cases = listOf(
        "whitespace XYZ" to { XyzParser.parse("100 200 12.5\n101 201 13").acceptedCount == 2 },
        "header + code" to { val r = XyzParser.parse("E,N,Z,Code\n100,200,12.5,CL", XyzImportOptions(layout=XyzLayout.XYZ_CODE)); r.headerSkipped && r.accepted.single().point.code == "CL" },
        "malformed row" to { val r = XyzParser.parse("100,200,12\n101,no,13", XyzImportOptions(delimiter=FieldDelimiter.COMMA, layout=XyzLayout.XYZ)); r.acceptedCount == 1 && r.rejectedCount == 1 },
        "duplicate warning" to { val r = XyzParser.parse("1 2 3\n1 2 3"); r.acceptedCount == 2 && r.warnings.size == 1 },
        "non-finite rejection" to { XyzParser.parse("NaN 2 3\n1 2 Infinity").rejectedCount == 2 },
        "comma decimal" to { val r = XyzParser.parse("1;2;3,5", XyzImportOptions(delimiter=FieldDelimiter.SEMICOLON, decimalSeparator=DecimalSeparator.COMMA, layout=XyzLayout.XYZ)); r.accepted.single().point.elevation == 3.5 },
    )
    var failed = 0
    cases.forEach { (name, check) ->
        val ok = runCatching(check).getOrDefault(false)
        println("${if (ok) "PASS" else "FAIL"} $name")
        if (!ok) failed++
    }
    println("RESULT: ${cases.size - failed} PASS, $failed FAIL")
    check(failed == 0) { "Smoke tests failed" }
}
