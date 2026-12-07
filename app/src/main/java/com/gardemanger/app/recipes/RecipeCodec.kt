package com.gardemanger.app.recipes

internal object RecipeCodec {
    fun encode(recipes: List<GeneratedRecipe>): String = buildString {
        append("{\"recipes\":[")
        recipes.forEachIndexed { index, recipe ->
            if (index > 0) append(',')
            appendRecipe(recipe)
        }
        append("]}")
    }

    fun decode(raw: String): List<GeneratedRecipe>? = try {
        val root = JsonParser(raw).parse() as? Map<*, *> ?: return null
        val recipes = root["recipes"] as? List<*> ?: return null
        recipes.map { item ->
            val obj = item as? Map<*, *> ?: return null
            GeneratedRecipe(
                title = obj.string("title"),
                description = obj.string("description"),
                prepMinutes = obj.int("prepMinutes"),
                cookMinutes = obj.int("cookMinutes"),
                servings = obj.int("servings"),
                usesExpiringSoon = obj["usesExpiringSoon"] == true,
                ingredients = (obj["ingredients"] as? List<*>)?.map { entry ->
                    val ingredient = entry as? Map<*, *> ?: return null
                    RecipeIngredient(
                        name = ingredient.string("name"),
                        quantity = ingredient.string("quantity"),
                        unit = ingredient.string("unit"),
                        fromInventory = ingredient["fromInventory"] == true,
                    )
                } ?: emptyList(),
                steps = (obj["steps"] as? List<*>)?.map { it as? String ?: return null } ?: emptyList(),
            )
        }
    } catch (_: Exception) {
        null
    }

    private fun StringBuilder.appendRecipe(recipe: GeneratedRecipe) {
        append('{')
        appendField("title", recipe.title)
        append(',')
        appendField("description", recipe.description)
        append(",\"prepMinutes\":").append(recipe.prepMinutes)
        append(",\"cookMinutes\":").append(recipe.cookMinutes)
        append(",\"servings\":").append(recipe.servings)
        append(",\"usesExpiringSoon\":").append(if (recipe.usesExpiringSoon) "true" else "false")
        append(",\"ingredients\":[")
        recipe.ingredients.forEachIndexed { index, ingredient ->
            if (index > 0) append(',')
            append('{')
            appendField("name", ingredient.name)
            append(',')
            appendField("quantity", ingredient.quantity)
            append(',')
            appendField("unit", ingredient.unit)
            append(",\"fromInventory\":").append(if (ingredient.fromInventory) "true" else "false")
            append('}')
        }
        append("],\"steps\":[")
        recipe.steps.forEachIndexed { index, step ->
            if (index > 0) append(',')
            append(jsonString(step))
        }
        append("]}")
    }

    private fun StringBuilder.appendField(name: String, value: String) {
        append('"').append(name).append("\":").append(jsonString(value))
    }
}

private fun Map<*, *>.string(key: String): String = this[key] as? String ?: ""

private fun Map<*, *>.int(key: String): Int = when (val value = this[key]) {
    is Int -> value
    is Long -> value.toInt()
    is Double -> value.toInt()
    else -> 0
}

internal fun jsonString(value: String): String = buildString {
    append('"')
    value.forEach { ch ->
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
    append('"')
}

internal fun parseJson(raw: String): Any? = try {
    JsonParser(raw).parse()
} catch (_: Exception) {
    null
}

private class JsonParser(private val text: String) {
    private var index = 0

    fun parse(): Any? {
        skip()
        val value = parseValue()
        skip()
        if (index != text.length) error("Trailing data")
        return value
    }

    private fun parseValue(): Any? {
        skip()
        if (index >= text.length) error("Unexpected end")
        return when (val ch = text[index]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", null)
            else -> if (ch == '-' || ch.isDigit()) parseNumber() else error("Unexpected '$ch'")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        val map = linkedMapOf<String, Any?>()
        skip()
        if (peek('}')) {
            index++
            return map
        }
        while (true) {
            skip()
            val key = parseString()
            skip()
            expect(':')
            map[key] = parseValue()
            skip()
            when (text.getOrNull(index)) {
                ',' -> index++
                '}' -> {
                    index++
                    return map
                }
                else -> error("Expected ',' or '}'")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skip()
        if (peek(']')) {
            index++
            return list
        }
        while (true) {
            list += parseValue()
            skip()
            when (text.getOrNull(index)) {
                ',' -> index++
                ']' -> {
                    index++
                    return list
                }
                else -> error("Expected ',' or ']'")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val out = StringBuilder()
        while (index < text.length) {
            when (val ch = text[index++]) {
                '"' -> return out.toString()
                '\\' -> {
                    val escaped = text.getOrNull(index++) ?: error("Bad escape")
                    out.append(
                        when (escaped) {
                            '"' -> '"'
                            '\\' -> '\\'
                            '/' -> '/'
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            'u' -> {
                                val hex = text.substring(index, index + 4)
                                index += 4
                                hex.toInt(16).toChar()
                            }
                            else -> error("Bad escape")
                        }
                    )
                }
                else -> out.append(ch)
            }
        }
        error("Unclosed string")
    }

    private fun parseNumber(): Double {
        val start = index
        if (peek('-')) index++
        while (index < text.length && (text[index].isDigit() || text[index] == '.')) index++
        return text.substring(start, index).toDouble()
    }

    private fun literal(word: String, value: Any?): Any? {
        if (!text.startsWith(word, index)) error("Expected $word")
        index += word.length
        return value
    }

    private fun expect(ch: Char) {
        if (index >= text.length || text[index] != ch) error("Expected '$ch'")
        index++
    }

    private fun peek(ch: Char): Boolean = index < text.length && text[index] == ch

    private fun skip() {
        while (index < text.length && text[index].isWhitespace()) index++
    }
}
