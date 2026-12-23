package com.approval;

import com.approval.util.StatisticsWorkbook;
import com.approval.vo.EfficiencyRow;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsWorkbookTest {
    @Test
    void readsBackNumericDurationsAndTextLabels() throws IOException {
        var row = new EfficiencyRow();
        row.setBusinessType("business_trip");
        row.setCompleted(2);
        row.setNodeName("部门审批");
        row.setDurationMs(2500);
        var data = StatisticsWorkbook.efficiency(List.of(row));
        try (var book = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            var record = book.getSheet("审批效率").getRow(1);
            assertEquals("部门审批", record.getCell(2).getStringCellValue());
            assertEquals(1.25, record.getCell(4).getNumericCellValue());
        }
    }
}
