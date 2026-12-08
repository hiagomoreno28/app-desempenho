package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DinheiroTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    private val ofx = """
        OFXHEADER:100
        DATA:OFXSGML
        <OFX><BANKMSGSRSV1><STMTTRNRS><STMTRS><BANKTRANLIST>
        <STMTTRN><TRNTYPE>DEBIT<DTPOSTED>20261203000000[-3:BRT]<TRNAMT>-54.90<FITID>a1<MEMO>IFOOD *RESTAURANTE</STMTTRN>
        <STMTTRN>
        <TRNTYPE>CREDIT
        <DTPOSTED>20261204
        <TRNAMT>200.00
        <FITID>a2
        <MEMO>PIX RECEBIDO JOAO
        </STMTTRN>
        <STMTTRN><TRNTYPE>DEBIT<DTPOSTED>20261206<TRNAMT>-79,00<FITID>a3<MEMO>PAG*LOJA 123
        </BANKTRANLIST></STMTRS></STMTTRNRS></BANKMSGSRSV1></OFX>
    """.trimIndent()

    @Test fun leOfx() {
        val l = Statement.parse(ofx)
        assertEquals(3, l.size)
        assertEquals(Statement.Line(d(2026, 12, 3), -54.90, "IFOOD *RESTAURANTE", "a1"), l[0])
        assertEquals(200.0, l[1].amount, 1e-9)
        assertEquals(-79.0, l[2].amount, 1e-9)
        assertEquals("PAG*LOJA 123", l[2].description)
    }

    @Test fun leCsvDeConta() {
        val csv = "Data;Valor;Identificador;Descrição\n03/12/2026;-18,40;x1;UBER *TRIP\n04/12/2026;1.200,00;x2;\"SALARIO; EMPRESA\"\n"
        val l = Statement.parse(csv)
        assertEquals(2, l.size)
        assertEquals(-18.40, l[0].amount, 1e-9)
        assertEquals("UBER *TRIP", l[0].description)
        assertEquals(1200.0, l[1].amount, 1e-9)
        assertEquals("SALARIO; EMPRESA", l[1].description)
    }

    @Test fun csvDeFaturaViraSaida() {
        val csv = "date,title,amount\n2026-12-05,Supermercado Bom Preco,187.32\n2026-12-05,Netflix.com,44.90\n"
        val l = Statement.parse(csv)
        assertEquals(listOf(-187.32, -44.90), l.map { it.amount })
        assertEquals(d(2026, 12, 5), l[0].day)
    }

    @Test fun numeros() {
        assertEquals(1234.56, Statement.number("R$ 1.234,56")!!, 1e-9)
        assertEquals(-10.0, Statement.number("(10,00)")!!, 1e-9)
        assertEquals(1234.5, Statement.number("1,234.50")!!, 1e-9)
        assertEquals(null, Statement.number("abc"))
    }

    @Test fun aprendeCategoriaEMarcaRepetido() {
        val existing = listOf(
            MoneyEntry(id = 1, day = d(2026, 11, 6), amount = 30.0, categoryId = 7, description = "PAG*LOJA 99"),
            MoneyEntry(id = 2, day = d(2026, 12, 5), amount = 44.90, categoryId = 3, description = "Netflix"),
        )
        assertEquals("PAG LOJA", Statement.key("PAG*LOJA 123"))
        val rows = Statement.rows(Statement.parse(ofx) + Statement.Line(d(2026, 12, 6), -44.90, "NETFLIX.COM"), existing, fallback = 1)
        val loja = rows.first { it.line.description.startsWith("PAG") }
        assertEquals(7L, loja.categoryId); assertTrue(loja.learned)
        assertTrue(rows.first { it.line.description == "NETFLIX.COM" }.duplicate)
        val pix = rows.first { it.line.amount > 0 }
        assertEquals(MoneyKind.Income, pix.kind); assertEquals(null, pix.categoryId)
        assertFalse(rows.first { it.line.description.startsWith("IFOOD") }.learned)
        assertEquals("extrato", loja.toEntry().payment)
        assertEquals(79.0, loja.toEntry().amount, 1e-9)
    }

    @Test fun orcamentoEContas() {
        val today = d(2026, 12, 8)
        val cats = listOf(MoneyCategory(id = 1, name = "Restaurantes", budget = 400.0), MoneyCategory(id = 2, name = "Mercado", budget = 800.0))
        val money = listOf(MoneyEntry(day = today, amount = 410.0, categoryId = 1), MoneyEntry(day = today, amount = 620.0, categoryId = 2))
        val over = MoneyAlerts.overBudget(cats, money, today)
        assertEquals(1, over.size); assertEquals(10.0, over[0].second, 1e-9)
        val rec = listOf(
            Recurring(id = 1, name = "Aluguel", amount = 1800.0, dayOfMonth = 9),
            Recurring(id = 2, name = "Internet", amount = 110.0, dayOfMonth = 20),
            Recurring(id = 3, name = "Luz", amount = 90.0, dayOfMonth = 5),
            Recurring(id = 4, name = "Salário", kind = MoneyKind.Income, amount = 5000.0, dayOfMonth = 10),
        )
        val bills = MoneyAlerts.bills(rec, money, today)
        assertEquals(listOf("Luz", "Aluguel", "Internet"), bills.map { it.recurring.name })
        assertEquals("venceu há 3 dias", bills[0].whenText)
        assertEquals("vence amanhã", bills[1].whenText)
        assertEquals(emptyList<MoneyAlerts.Bill>(), MoneyAlerts.toRemind(bills))
        assertEquals(listOf("Aluguel"), MoneyAlerts.toRemind(MoneyAlerts.bills(rec, money, today - 1)).map { it.recurring.name })
    }
}
