package com.example.sb

import android.content.Context

class Store(c: Context) {
    private val p = c.getSharedPreferences("sb", 0)

    fun boards(): MutableList<String> {
        val l = (p.getString("boards", "") ?: "").split("\n")
            .filter { it.isNotBlank() }.toMutableList()
        if (l.isEmpty()) l.add("Board 1")
        return l
    }

    fun saveBoards(l: List<String>) =
        p.edit().putString("boards", l.joinToString("\n")).apply()

    var current: String
        get() {
            val c = p.getString("cur", null)
            return if (c != null && c in boards()) c else boards()[0]
        }
        set(v) { p.edit().putString("cur", v).apply() }

    fun items(b: String): MutableList<String> =
        (p.getString("b_$b", "") ?: "").split("\n")
            .filter { it.isNotBlank() }.toMutableList()

    fun saveItems(b: String, l: List<String>) =
        p.edit().putString("b_$b", l.joinToString("\n")).apply()

    fun addBoard(n: String) {
        val l = boards()
        if (n !in l) { l.add(n); saveBoards(l) }
        current = n
    }

    fun deleteBoard(n: String) {
        val l = boards(); l.remove(n); saveBoards(l)
        p.edit().remove("b_$n").apply()
        current = boards()[0]
    }
}
