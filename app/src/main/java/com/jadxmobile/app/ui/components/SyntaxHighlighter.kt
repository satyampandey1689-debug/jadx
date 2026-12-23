package com.jadxmobile.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.jadxmobile.app.ui.theme.JadxColors

object SyntaxHighlighter {

    private val JAVA_KEYWORDS = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
        "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
        "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
        "interface", "long", "native", "new", "package", "private", "protected", "public",
        "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
        "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false",
        "null", "var", "record", "sealed", "permits", "fun", "val", "object", "companion",
        "override", "suspend", "when"
    )

    private val SMALI_DIRECTIVES = setOf(
        ".class", ".super", ".source", ".implements", ".field", ".end", ".method", ".registers",
        ".locals", ".param", ".line", ".local", ".restart", ".prologue", ".epilogue",
        ".annotation", ".subannotation", ".array-data", ".packed-switch", ".sparse-switch",
        ".catch", ".catchall", "public", "private", "protected", "static", "final",
        "constructor", "synthetic", "bridge", "varargs", "abstract", "interface", "enum",
        "return-void", "return-object", "return", "invoke-virtual", "invoke-direct",
        "invoke-static", "invoke-super", "invoke-interface", "const-string", "const/4",
        "const/16", "const", "if-eqz", "if-nez", "if-eq", "if-ne", "goto", "new-instance",
        "iget-object", "iput-object", "sget-object", "sput-object", "move-result-object",
        "move-result", "check-cast"
    )

    private val IDENT_REGEX = Regex("@?[A-Za-z_.][A-Za-z0-9_.-]*|0x[0-9a-fA-F_]+|\\d+(?:\\.\\d+)?[fFdDlL]?")
    private val XML_TOKEN_REGEX = Regex("<!--.*?-->|</?[A-Za-z0-9_.:-]+|/?>|\"[^\"]*\"|\\s([A-Za-z0-9_.:-]+)=")

    fun highlightLine(line: String, ext: String): AnnotatedString {
        if (line.isEmpty()) return AnnotatedString("")
        return when (ext.lowercase()) {
            ".java", ".kt", ".aidl", ".gradle" -> highlightJavaLine(line)
            ".smali" -> highlightSmaliLine(line)
            ".xml", ".html", ".svg" -> highlightXmlLine(line)
            ".json" -> highlightJsonLine(line)
            else -> AnnotatedString(line)
        }
    }

    private fun highlightJavaLine(line: String): AnnotatedString = buildAnnotatedString {
        append(line)
        var i = 0
        val n = line.length
        while (i < n) {
            if (i + 1 < n && line[i] == '/' && line[i + 1] == '/') {
                addStyle(
                    SpanStyle(color = JadxColors.TokComment, fontStyle = FontStyle.Italic),
                    i,
                    n
                )
                break
            }
            if (i + 1 < n && line[i] == '/' && line[i + 1] == '*') {
                val end = line.indexOf("*/", i + 2)
                val segEnd = if (end == -1) n else end + 2
                addStyle(
                    SpanStyle(color = JadxColors.TokComment, fontStyle = FontStyle.Italic),
                    i,
                    segEnd
                )
                i = segEnd
                continue
            }
            if (line[i] == '"' || line[i] == '\'') {
                val q = line[i]
                var j = i + 1
                while (j < n && line[j] != q) {
                    if (line[j] == '\\') j++
                    j++
                }
                val segEnd = (j + 1).coerceAtMost(n)
                addStyle(SpanStyle(color = JadxColors.TokString), i, segEnd)
                i = segEnd
                continue
            }
            var j = i
            while (
                j < n &&
                line[j] != '"' &&
                line[j] != '\'' &&
                !(j + 1 < n && line[j] == '/' && (line[j + 1] == '/' || line[j + 1] == '*'))
            ) {
                j++
            }
            val chunk = line.substring(i, j)
            IDENT_REGEX.findAll(chunk).forEach { m ->
                val tok = m.value
                val start = i + m.range.first
                val end = i + m.range.last + 1
                when {
                    tok.startsWith("@") -> addStyle(SpanStyle(color = JadxColors.TokAnnotation), start, end)
                    tok[0].isDigit() -> addStyle(SpanStyle(color = JadxColors.TokNumber), start, end)
                    JAVA_KEYWORDS.contains(tok) -> addStyle(
                        SpanStyle(color = JadxColors.TokKeyword, fontWeight = FontWeight.Medium),
                        start,
                        end
                    )
                    tok[0].isUpperCase() -> addStyle(SpanStyle(color = JadxColors.TokType), start, end)
                }
            }
            i = j
        }
    }

    private fun highlightSmaliLine(line: String): AnnotatedString = buildAnnotatedString {
        append(line)
        val trimmed = line.trimStart()
        val hashIdx = line.indexOf('#')
        val codeEnd = if (hashIdx >= 0) {
            addStyle(SpanStyle(color = JadxColors.TokComment, fontStyle = FontStyle.Italic), hashIdx, line.length)
            hashIdx
        } else {
            line.length
        }

        val codePart = line.substring(0, codeEnd)
        // Highlight strings
        var idx = 0
        while (idx < codePart.length) {
            if (codePart[idx] == '"') {
                var j = idx + 1
                while (j < codePart.length && codePart[j] != '"') {
                    if (codePart[j] == '\\') j++
                    j++
                }
                val end = (j + 1).coerceAtMost(codePart.length)
                addStyle(SpanStyle(color = JadxColors.TokString), idx, end)
                idx = end
            } else {
                idx++
            }
        }
        IDENT_REGEX.findAll(codePart).forEach { m ->
            val tok = m.value
            val start = m.range.first
            val end = m.range.last + 1
            when {
                SMALI_DIRECTIVES.contains(tok) -> addStyle(
                    SpanStyle(color = JadxColors.TokKeyword, fontWeight = FontWeight.Medium),
                    start,
                    end
                )
                tok.startsWith("L") && tok.contains("/") -> addStyle(
                    SpanStyle(color = JadxColors.TokType),
                    start,
                    end
                )
                tok.matches(Regex("[vp]\\d+")) -> addStyle(
                    SpanStyle(color = JadxColors.TokAnnotation),
                    start,
                    end
                )
                tok.startsWith("0x") || tok[0].isDigit() -> addStyle(
                    SpanStyle(color = JadxColors.TokNumber),
                    start,
                    end
                )
            }
        }
        if (trimmed.startsWith(".")) {
            val firstWordEnd = line.indexOf(' ', line.indexOf('.')).let { if (it == -1) codeEnd else it }
            if (firstWordEnd > line.indexOf('.')) {
                addStyle(
                    SpanStyle(color = JadxColors.TokKeyword, fontWeight = FontWeight.Medium),
                    line.indexOf('.'),
                    firstWordEnd
                )
            }
        }
    }

    private fun highlightXmlLine(line: String): AnnotatedString = buildAnnotatedString {
        append(line)
        XML_TOKEN_REGEX.findAll(line).forEach { m ->
            val tok = m.value
            val start = m.range.first
            val end = m.range.last + 1
            when {
                tok.startsWith("<!--") -> addStyle(
                    SpanStyle(color = JadxColors.TokComment, fontStyle = FontStyle.Italic),
                    start,
                    end
                )
                tok.startsWith("\"") -> addStyle(SpanStyle(color = JadxColors.TokString), start, end)
                tok.startsWith("<") || tok.endsWith(">") -> addStyle(
                    SpanStyle(color = JadxColors.TokTag),
                    start,
                    end
                )
                m.groups[1] != null -> {
                    val g = m.groups[1]!!
                    addStyle(SpanStyle(color = JadxColors.TokAttr), g.range.first, g.range.last + 1)
                }
            }
        }
    }

    private fun highlightJsonLine(line: String): AnnotatedString = buildAnnotatedString {
        append(line)
        Regex("\"([^\"\\\\]|\\\\.)*\"\\s*:?").findAll(line).forEach { m ->
            val isKey = m.value.trimEnd().endsWith(":")
            val color = if (isKey) JadxColors.TokAnnotation else JadxColors.TokString
            addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
        }
        Regex(":\\s*(true|false|null|-?\\d+(?:\\.\\d+)?)").findAll(line).forEach { m ->
            val g = m.groups[1] ?: return@forEach
            val color = if (g.value[0].isDigit() || g.value[0] == '-') JadxColors.TokNumber else JadxColors.TokKeyword
            addStyle(SpanStyle(color = color), g.range.first, g.range.last + 1)
        }
    }
}
