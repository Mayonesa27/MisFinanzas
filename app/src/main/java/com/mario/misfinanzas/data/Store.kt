package com.mario.misfinanzas.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

object Repo {
    private lateinit var file: File
    private lateinit var appContext: Context
    private var ready = false

    var data by mutableStateOf(AppData())
        private set

    fun init(context: Context) {
        if (ready) return
        appContext = context.applicationContext
        file = File(context.filesDir, "mis_finanzas.json")
        data = if (file.exists()) {
            runCatching { decodeData(file.readText(Charsets.UTF_8)) }.getOrNull() ?: AppData()
        } else {
            AppData()
        }
        ready = true
        applyRecurrings()
        save()
    }

    private fun save() {
        if (::file.isInitialized) {
            val text = encodeData(data)
            runCatching { file.writeText(text, Charsets.UTF_8) }
            ExternalBackup.sync(appContext, text)
        }
    }

    private fun set(newData: AppData) {
        data = newData
        save()
    }

    private fun newId(): Long {
        val d = data
        val ids = buildList {
            addAll(d.accounts.map { it.id })
            addAll(d.categories.map { it.id })
            addAll(d.transactions.map { it.id })
            addAll(d.budgets.map { it.id })
            addAll(d.assets.map { it.id })
            addAll(d.buys.map { it.id })
            addAll(d.sells.map { it.id })
            addAll(d.dividends.map { it.id })
            addAll(d.interests.map { it.id })
            addAll(d.recurrings.map { it.id })
        }
        return (ids.maxOrNull() ?: 0L) + 1L
    }

    // ----- Cuentas -----
    fun upsertAccount(item: Account) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.accounts.any { it.id == saved.id }
        set(
            data.copy(
                accounts = if (exists) data.accounts.map { if (it.id == saved.id) saved else it }
                else data.accounts + saved
            )
        )
    }

    fun deleteAccount(id: Long) {
        set(data.copy(accounts = data.accounts.filter { it.id != id }))
    }

    fun setAccountArchived(id: Long, archived: Boolean) {
        set(
            data.copy(
                accounts = data.accounts.map { if (it.id == id) it.copy(archived = archived) else it }
            )
        )
    }

    // ----- Categorías -----
    fun upsertCategory(item: Category) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.categories.any { it.id == saved.id }
        set(
            data.copy(
                categories = if (exists) data.categories.map { if (it.id == saved.id) saved else it }
                else data.categories + saved
            )
        )
    }

    fun deleteCategory(id: Long) {
        set(
            data.copy(
                categories = data.categories.filter { it.id != id },
                budgets = data.budgets.filter { it.categoryId != id },
            )
        )
    }

    // ----- Presupuestos -----
    fun upsertBudget(item: Budget) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val kept = data.budgets.filter { it.id != saved.id && it.categoryId != saved.categoryId }
        set(data.copy(budgets = kept + saved))
    }

    fun deleteBudget(id: Long) {
        set(data.copy(budgets = data.budgets.filter { it.id != id }))
    }

    // ----- Movimientos -----
    fun upsertTxn(item: Txn) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.transactions.any { it.id == saved.id }
        set(
            data.copy(
                transactions = if (exists) data.transactions.map { if (it.id == saved.id) saved else it }
                else data.transactions + saved
            )
        )
    }

    fun deleteTxn(id: Long) {
        set(data.copy(transactions = data.transactions.filter { it.id != id }))
    }

    fun setTxnHidden(id: Long, hidden: Boolean) {
        set(
            data.copy(
                transactions = data.transactions.map { if (it.id == id) it.copy(hidden = hidden) else it }
            )
        )
    }

    // ----- Cartera -----
    fun upsertAsset(item: Asset) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.assets.any { it.id == saved.id }
        set(
            data.copy(
                assets = if (exists) data.assets.map { if (it.id == saved.id) saved else it }
                else data.assets + saved
            )
        )
    }

    fun deleteAsset(id: Long) {
        set(
            data.copy(
                assets = data.assets.filter { it.id != id },
                buys = data.buys.filter { it.assetId != id },
                sells = data.sells.filter { it.assetId != id },
                dividends = data.dividends.filter { it.assetId != id },
            )
        )
    }

    fun upsertBuy(item: Buy) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.buys.any { it.id == saved.id }
        set(
            data.copy(
                buys = if (exists) data.buys.map { if (it.id == saved.id) saved else it }
                else data.buys + saved
            )
        )
    }

    fun deleteBuy(id: Long) {
        set(data.copy(buys = data.buys.filter { it.id != id }))
    }

    fun upsertSell(item: Sell) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.sells.any { it.id == saved.id }
        set(
            data.copy(
                sells = if (exists) data.sells.map { if (it.id == saved.id) saved else it }
                else data.sells + saved
            )
        )
    }

    fun deleteSell(id: Long) {
        set(data.copy(sells = data.sells.filter { it.id != id }))
    }

    fun upsertDividend(item: Dividend) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.dividends.any { it.id == saved.id }
        set(
            data.copy(
                dividends = if (exists) data.dividends.map { if (it.id == saved.id) saved else it }
                else data.dividends + saved
            )
        )
    }

    fun deleteDividend(id: Long) {
        set(data.copy(dividends = data.dividends.filter { it.id != id }))
    }

    fun upsertInterest(item: Interest) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.interests.any { it.id == saved.id }
        set(
            data.copy(
                interests = if (exists) data.interests.map { if (it.id == saved.id) saved else it }
                else data.interests + saved
            )
        )
    }

    fun deleteInterest(id: Long) {
        set(data.copy(interests = data.interests.filter { it.id != id }))
    }

    // ----- Movimientos fijos (gastos e ingresos que se repiten) -----
    fun upsertRecurring(item: Recurring) {
        val saved = if (item.id == 0L) item.copy(id = newId()) else item
        val exists = data.recurrings.any { it.id == saved.id }
        set(
            data.copy(
                recurrings = if (exists) data.recurrings.map { if (it.id == saved.id) saved else it }
                else data.recurrings + saved
            )
        )
        applyRecurrings()
    }

    fun deleteRecurring(id: Long) {
        set(data.copy(recurrings = data.recurrings.filter { it.id != id }))
    }

    fun setRecurringActive(id: Long, active: Boolean) {
        set(data.copy(recurrings = data.recurrings.map { if (it.id == id) it.copy(active = active) else it }))
        if (active) applyRecurrings()
    }

    /** Crea los movimientos que falten de cada fijo hasta hoy. */
    fun applyRecurrings() {
        val today = LocalDate.now()
        val newTxns = mutableListOf<Txn>()
        var nextId = newId()
        var changed = false
        val updated = data.recurrings.map { r ->
            if (!r.active || r.amount <= 0.0 || r.startDate.isAfter(today)) return@map r
            var cursor = r.lastApplied?.nextRepeat(r.repeat) ?: r.startDate
            var last = r.lastApplied
            var guard = 0
            while (!cursor.isAfter(today) && guard < 1000) {
                newTxns.add(
                    Txn(
                        id = nextId++,
                        type = r.type,
                        amount = r.amount,
                        accountId = r.accountId,
                        categoryId = r.categoryId,
                        date = cursor,
                        note = r.note,
                    )
                )
                last = cursor
                cursor = cursor.nextRepeat(r.repeat)
                guard++
            }
            if (last != r.lastApplied) {
                changed = true
                r.copy(lastApplied = last)
            } else {
                r
            }
        }
        if (changed) {
            set(data.copy(transactions = data.transactions + newTxns, recurrings = updated))
        }
    }

    // ----- Copia de seguridad -----
    fun exportJson(): String = encodeData(data)

    fun importJson(text: String): Boolean {
        val parsed = runCatching { decodeData(text) }.getOrNull() ?: return false
        set(parsed)
        return true
    }

    fun reset() {
        set(AppData())
    }
}

// ---------- JSON ----------

fun encodeData(d: AppData): String {
    val root = JSONObject()
    root.put("app", "MisFinanzas")
    root.put("version", 1)

    root.put("accounts", JSONArray().apply {
        d.accounts.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("type", a.type)
                put("initialBalance", a.initialBalance)
                put("color", a.color)
                put("section", a.section)
                put("archived", a.archived)
            })
        }
    })
    root.put("categories", JSONArray().apply {
        d.categories.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("type", c.type.name)
                put("emoji", c.emoji)
                put("color", c.color)
                put("hidden", c.hidden)
            })
        }
    })
    root.put("transactions", JSONArray().apply {
        d.transactions.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type.name)
                put("amount", t.amount)
                put("accountId", t.accountId)
                if (t.toAccountId != null) put("toAccountId", t.toAccountId)
                if (t.categoryId != null) put("categoryId", t.categoryId)
                put("date", t.date.toString())
                put("note", t.note)
                if (t.excludeFromTotals) put("excludeFromTotals", true)
                if (t.hidden) put("hidden", true)
            })
        }
    })
    root.put("budgets", JSONArray().apply {
        d.budgets.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                if (b.categoryId != null) put("categoryId", b.categoryId) else put("categoryId", JSONObject.NULL)
                put("amount", b.amount)
            })
        }
    })
    root.put("assets", JSONArray().apply {
        d.assets.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("note", a.note)
            })
        }
    })
    root.put("buys", JSONArray().apply {
        d.buys.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("assetId", b.assetId)
                put("date", b.date.toString())
                put("shares", b.shares)
                put("price", b.price)
                put("taxes", b.taxes)
                put("note", b.note)
            })
        }
    })
    root.put("sells", JSONArray().apply {
        d.sells.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("assetId", s.assetId)
                put("date", s.date.toString())
                put("shares", s.shares)
                put("price", s.price)
                put("taxes", s.taxes)
                put("note", s.note)
            })
        }
    })
    root.put("dividends", JSONArray().apply {
        d.dividends.forEach { dv ->
            put(JSONObject().apply {
                put("id", dv.id)
                put("assetId", dv.assetId)
                put("date", dv.date.toString())
                put("shares", dv.shares)
                put("perShare", dv.perShare)
                put("taxes", dv.taxes)
                put("note", dv.note)
            })
        }
    })
    root.put("recurrings", JSONArray().apply {
        d.recurrings.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("type", r.type.name)
                put("amount", r.amount)
                put("accountId", r.accountId)
                if (r.categoryId != null) put("categoryId", r.categoryId)
                put("note", r.note)
                put("startDate", r.startDate.toString())
                put("repeat", r.repeat.name)
                if (r.lastApplied != null) put("lastApplied", r.lastApplied.toString())
                put("active", r.active)
            })
        }
    })
    root.put("interests", JSONArray().apply {
        d.interests.forEach { i ->
            put(JSONObject().apply {
                put("id", i.id)
                put("date", i.date.toString())
                put("gross", i.gross)
                put("taxes", i.taxes)
                put("note", i.note)
            })
        }
    })
    return root.toString(2)
}

fun decodeData(text: String): AppData? = runCatching {
    val root = JSONObject(text)
    val accounts = mutableListOf<Account>()
    val ja = root.optJSONArray("accounts") ?: JSONArray()
    for (i in 0 until ja.length()) {
        val o = ja.getJSONObject(i)
        val accType = o.optString("type", "Efectivo")
        accounts.add(
            Account(
                id = o.getLong("id"),
                name = o.optString("name", "Cuenta"),
                type = accType,
                initialBalance = o.optDouble("initialBalance", 0.0),
                color = o.optLong("color", 0xFF0F766E),
                section = o.optString("section", "").ifBlank { sectionForType(accType) },
                archived = o.optBoolean("archived", false),
            )
        )
    }

    val categories = mutableListOf<Category>()
    val jc = root.optJSONArray("categories") ?: JSONArray()
    for (i in 0 until jc.length()) {
        val o = jc.getJSONObject(i)
        categories.add(
            Category(
                id = o.getLong("id"),
                name = o.optString("name", "Categoría"),
                type = runCatching { TxType.valueOf(o.optString("type", "EXPENSE")) }.getOrDefault(TxType.EXPENSE),
                emoji = o.optString("emoji", "other"),
                color = o.optLong("color", 0xFF64748B),
                hidden = o.optBoolean("hidden", false),
            )
        )
    }
    if (categories.none { it.id == ADJUST_CATEGORY_INCOME_ID }) categories.add(adjustmentCategory(TxType.INCOME))
    if (categories.none { it.id == ADJUST_CATEGORY_EXPENSE_ID }) categories.add(adjustmentCategory(TxType.EXPENSE))

    val transactions = mutableListOf<Txn>()
    val jt = root.optJSONArray("transactions") ?: JSONArray()
    for (i in 0 until jt.length()) {
        val o = jt.getJSONObject(i)
        transactions.add(
            Txn(
                id = o.getLong("id"),
                type = runCatching { TxType.valueOf(o.getString("type")) }.getOrDefault(TxType.EXPENSE),
                amount = o.optDouble("amount", 0.0),
                accountId = o.optLong("accountId", 0L),
                toAccountId = if (o.has("toAccountId") && !o.isNull("toAccountId")) o.getLong("toAccountId") else null,
                categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                date = LocalDate.parse(o.optString("date", LocalDate.now().toString())),
                note = o.optString("note", ""),
                excludeFromTotals = o.optBoolean("excludeFromTotals", false),
                hidden = o.optBoolean("hidden", false),
            )
        )
    }

    val budgets = mutableListOf<Budget>()
    val jb = root.optJSONArray("budgets") ?: JSONArray()
    for (i in 0 until jb.length()) {
        val o = jb.getJSONObject(i)
        budgets.add(
            Budget(
                id = o.getLong("id"),
                categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                amount = o.optDouble("amount", 0.0),
            )
        )
    }

    val assets = mutableListOf<Asset>()
    val jas = root.optJSONArray("assets") ?: JSONArray()
    for (i in 0 until jas.length()) {
        val o = jas.getJSONObject(i)
        assets.add(Asset(o.getLong("id"), o.optString("name", "Valor"), o.optString("note", "")))
    }

    val buys = mutableListOf<Buy>()
    val jbu = root.optJSONArray("buys") ?: JSONArray()
    for (i in 0 until jbu.length()) {
        val o = jbu.getJSONObject(i)
        buys.add(
            Buy(
                id = o.getLong("id"),
                assetId = o.getLong("assetId"),
                date = LocalDate.parse(o.optString("date", LocalDate.now().toString())),
                shares = o.optDouble("shares", 0.0),
                price = o.optDouble("price", 0.0),
                taxes = o.optDouble("taxes", 0.0),
                note = o.optString("note", ""),
            )
        )
    }

    val sells = mutableListOf<Sell>()
    val jse = root.optJSONArray("sells") ?: JSONArray()
    for (i in 0 until jse.length()) {
        val o = jse.getJSONObject(i)
        sells.add(
            Sell(
                id = o.getLong("id"),
                assetId = o.getLong("assetId"),
                date = LocalDate.parse(o.optString("date", LocalDate.now().toString())),
                shares = o.optDouble("shares", 0.0),
                price = o.optDouble("price", 0.0),
                taxes = o.optDouble("taxes", 0.0),
                note = o.optString("note", ""),
            )
        )
    }

    val dividends = mutableListOf<Dividend>()
    val jdi = root.optJSONArray("dividends") ?: JSONArray()
    for (i in 0 until jdi.length()) {
        val o = jdi.getJSONObject(i)
        dividends.add(
            Dividend(
                id = o.getLong("id"),
                assetId = o.getLong("assetId"),
                date = LocalDate.parse(o.optString("date", LocalDate.now().toString())),
                shares = o.optDouble("shares", 0.0),
                perShare = o.optDouble("perShare", 0.0),
                taxes = o.optDouble("taxes", 0.0),
                note = o.optString("note", ""),
            )
        )
    }

    val interests = mutableListOf<Interest>()
    val jin = root.optJSONArray("interests") ?: JSONArray()
    for (i in 0 until jin.length()) {
        val o = jin.getJSONObject(i)
        interests.add(
            Interest(
                id = o.getLong("id"),
                date = LocalDate.parse(o.optString("date", LocalDate.now().toString())),
                gross = o.optDouble("gross", 0.0),
                taxes = o.optDouble("taxes", 0.0),
                note = o.optString("note", ""),
            )
        )
    }

    val recurrings = mutableListOf<Recurring>()
    val jre = root.optJSONArray("recurrings") ?: JSONArray()
    for (i in 0 until jre.length()) {
        val o = jre.getJSONObject(i)
        val lastApplied = o.optString("lastApplied", "").takeIf { it.isNotBlank() }
        recurrings.add(
            Recurring(
                id = o.getLong("id"),
                type = runCatching { TxType.valueOf(o.optString("type", "EXPENSE")) }.getOrDefault(TxType.EXPENSE),
                amount = o.optDouble("amount", 0.0),
                accountId = o.getLong("accountId"),
                categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                note = o.optString("note", ""),
                startDate = LocalDate.parse(o.optString("startDate", LocalDate.now().toString())),
                repeat = runCatching { RepeatType.valueOf(o.optString("repeat", "MONTHLY")) }.getOrDefault(RepeatType.MONTHLY),
                lastApplied = lastApplied?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                active = o.optBoolean("active", true),
            )
        )
    }

    AppData(
        accounts = accounts,
        categories = categories,
        transactions = transactions,
        budgets = budgets,
        assets = assets,
        buys = buys,
        sells = sells,
        dividends = dividends,
        interests = interests,
        recurrings = recurrings,
    )
}.getOrNull()
