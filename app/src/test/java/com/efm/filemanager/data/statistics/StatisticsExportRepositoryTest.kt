package com.efm.filemanager.data.statistics

import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticsExportRepositoryTest {
    @Test
    fun `an empty row list is just the header`() {
        assertEquals("Metric,Value", emptyList<Pair<String, String>>().toCsv())
    }

    @Test
    fun `plain fields need no quoting`() {
        assertEquals("Metric,Value\nStorage used,1.2 GB", listOf("Storage used" to "1.2 GB").toCsv())
    }

    @Test
    fun `a field containing a comma is quoted`() {
        assertEquals("Metric,Value\n\"a, b\",1", listOf("a, b" to "1").toCsv())
    }

    @Test
    fun `a field containing a quote is quoted and doubled`() {
        assertEquals("Metric,Value\n\"say \"\"hi\"\"\",1", listOf("say \"hi\"" to "1").toCsv())
    }

    @Test
    fun `multiple rows join with newlines in order`() {
        assertEquals("Metric,Value\nA,1\nB,2", listOf("A" to "1", "B" to "2").toCsv())
    }
}
