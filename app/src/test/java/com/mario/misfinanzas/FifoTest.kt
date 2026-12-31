package com.mario.misfinanzas

import com.mario.misfinanzas.data.Account
import com.mario.misfinanzas.data.AppData
import com.mario.misfinanzas.data.Asset
import com.mario.misfinanzas.data.Buy
import com.mario.misfinanzas.data.Dividend
import com.mario.misfinanzas.data.Interest
import com.mario.misfinanzas.data.Sell
import com.mario.misfinanzas.data.TxType
import com.mario.misfinanzas.data.Txn
import com.mario.misfinanzas.data.accountBalance
import com.mario.misfinanzas.data.fifoCost
import com.mario.misfinanzas.data.investmentTotals
import com.mario.misfinanzas.data.isAssetActive
import com.mario.misfinanzas.data.summaryFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FifoTest {

    private fun assertMoney(expected: Double, actual: Double) {
        assertEquals(expected, actual, 1e-6)
    }

    @Test
    fun fifo_uses_oldest_buys_first() {
        val buys = listOf(
            Buy(1L, 1L, LocalDate.of(2025, 1, 1), 30.0, 15.0, 0.0),
            Buy(2L, 1L, LocalDate.of(2025, 1, 2), 20.0, 13.0, 0.0),
        )
        fun costForSold(shares: Double): Double =
            fifoCost(buys, listOf(Sell(1L, 1L, LocalDate.of(2025, 2, 1), shares, 20.0, 0.0)))

        assertMoney(375.0, costForSold(25.0)) // 25 x 15
        assertMoney(515.0, costForSold(35.0)) // 30 x 15 + 5 x 13
        assertMoney(150.0, costForSold(10.0)) // 10 x 15
        assertMoney(710.0, costForSold(50.0)) // 30 x 15 + 20 x 13
        assertMoney(0.0, costForSold(0.0))
    }

    @Test
    fun reposl_and_meta_match_excel() {
        val reposl = Asset(1L, "Repsol")
        val meta = Asset(2L, "Meta Platforms")

        val buyRepsol = Buy(1L, 1L, LocalDate.of(2025, 5, 1), 30.395136, 16.45, 2.0)
        val sellRepsol1 = Sell(2L, 1L, LocalDate.of(2025, 9, 1), 30.0, 24.94, 1.0)
        val sellRepsol2 = Sell(3L, 1L, LocalDate.of(2025, 9, 2), 0.395136, 25.45, 1.0)
        val divRepsol1 = Dividend(4L, 1L, LocalDate.of(2025, 7, 1), 30.395136, 0.5, 30.395136 * 0.5 * 0.19)
        val divRepsol2 = Dividend(5L, 1L, LocalDate.of(2025, 12, 1), 30.395136, 0.551, 30.395136 * 0.551 * 0.19)

        val buyMeta = Buy(6L, 2L, LocalDate.of(2025, 6, 1), 0.0363, 0.0, 0.0)
        val sellMeta = Sell(7L, 2L, LocalDate.of(2025, 10, 1), 0.0363, 601.4, 1.0)
        val divMeta1 = Dividend(8L, 2L, LocalDate.of(2025, 8, 1), 0.0363, 0.49, 0.0)
        val divMeta2 = Dividend(9L, 2L, LocalDate.of(2025, 9, 1), 0.0363, 0.49, 0.0)
        val divMeta3 = Dividend(10L, 2L, LocalDate.of(2025, 11, 1), 0.0363, 0.49, 0.0)

        val data = AppData(
            accounts = emptyList(),
            categories = emptyList(),
            assets = listOf(reposl, meta),
            buys = listOf(buyRepsol, buyMeta),
            sells = listOf(sellRepsol1, sellRepsol2, sellMeta),
            dividends = listOf(divRepsol1, divRepsol2, divMeta1, divMeta2, divMeta3),
            interests = listOf(Interest(11L, LocalDate.of(2025, 12, 31), 78.26, 0.0, "Intereses")),
        )

        val reposlSummary = summaryFor(reposl, data)
        assertMoney(501.9999872, reposlSummary.compras)
        assertMoney(756.2562112, reposlSummary.ventas)
        assertMoney(501.9999872, reposlSummary.fifoCost)
        assertMoney(0.0, reposlSummary.remainingShares)
        assertMoney(280.13190722816, reposlSummary.balance)
        assertFalse(isAssetActive(reposlSummary))

        val metaSummary = summaryFor(meta, data)
        assertMoney(0.0, metaSummary.compras)
        assertMoney(20.83082, metaSummary.ventas)
        assertMoney(0.0, metaSummary.fifoCost)
        assertMoney(20.884181, metaSummary.balance)
        assertFalse(isAssetActive(metaSummary))

        val totals = investmentTotals(data)
        assertMoney(501.9999872, totals.compras)
        assertMoney(777.0870312, totals.ventas)
        assertMoney(275.087044, totals.ganancias)
        assertMoney(25.92904422816, totals.dividendos)
        assertMoney(78.26, totals.intereses)
        assertMoney(379.27608822816, totals.totalGanado)
    }

    @Test
    fun account_balances_include_transfers() {
        val cash = Account(1L, "Efectivo", "Efectivo", 100.0)
        val bank = Account(2L, "Banco", "Banco", 0.0)
        val data = AppData(
            accounts = listOf(cash, bank),
            categories = emptyList(),
            transactions = listOf(
                Txn(1L, TxType.INCOME, 50.0, 1L, date = LocalDate.of(2025, 1, 1)),
                Txn(2L, TxType.EXPENSE, 20.0, 1L, date = LocalDate.of(2025, 1, 2)),
                Txn(3L, TxType.TRANSFER, 30.0, 1L, toAccountId = 2L, date = LocalDate.of(2025, 1, 3)),
            ),
        )
        assertMoney(100.0, accountBalance(cash, data)) // 100 + 50 - 20 - 30
        assertMoney(30.0, accountBalance(bank, data))
        assertTrue(accountBalance(cash, data) + accountBalance(bank, data) == 130.0)
    }
}
