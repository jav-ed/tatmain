package com.example.quran.core.data

/**
 * Splits a CSV text into its records, each a list of fields, as RFC 4180 writes them: a field in quotes may hold commas and line breaks, and `""` is one quote in it.
 * The letters of a field are kept as they are. A quote in the middle of a bare field or one that never closes is an error.
 */
internal object CsvRecords {
    fun parse(content: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        var at = 0
        while (at < content.length) {
            val field = StringBuilder()
            if (content[at] == '"') {
                at++
                while (true) {
                    val quote = content.indexOf('"', at)
                    require(quote >= 0) { "Record ${records.size + 1} opens a quote that never closes" }
                    field.append(content, at, quote)
                    at = quote + 1
                    if (content.getOrNull(at) != '"') break
                    field.append('"')
                    at++
                }
            } else {
                val end = content.indexOfAny(ENDS, at).let { if (it < 0) content.length else it }
                field.append(content, at, end)
                at = end
            }
            fields += field.toString()
            when {
                at == content.length -> { records += fields; fields = mutableListOf() }
                content[at] == ',' -> at++.also { if (at == content.length) fields += "" }
                content.startsWith("\r\n", at) -> { records += fields; fields = mutableListOf(); at += 2 }
                content[at] == '\n' -> { records += fields; fields = mutableListOf(); at++ }
                else -> error("Record ${records.size + 1} has a letter or a quote where a field should end")
            }
        }
        if (fields.isNotEmpty()) records += fields
        return records
    }

    private val ENDS = charArrayOf(',', '\r', '\n', '"')
}
