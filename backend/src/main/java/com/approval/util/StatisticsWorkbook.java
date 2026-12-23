package com.approval.util;

import com.approval.vo.CashStatisticsVO;
import com.approval.vo.EfficiencyRow;
import com.approval.vo.TripStatisticsVO;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public final class StatisticsWorkbook {
    private StatisticsWorkbook() {}

    public static byte[] trips(TripStatisticsVO data) throws IOException {
        return build(w -> {
            sheet(w, "部门", "部门,申请数,总金额（元）", data.getDeptStats(),
                    r -> new Object[]{r.getDeptName(), r.getCount(), r.getTotalAmount()});
            sheet(w, "月份", "月份,申请数,总金额（元）", data.getMonthStats(),
                    r -> new Object[]{r.getMonth(), r.getCount(), r.getTotalAmount()});
            sheet(w, "申请人", "申请人,申请数,总金额（元）", data.getUserStats(),
                    r -> new Object[]{r.getUserName(), r.getCount(), r.getTotalAmount()});
        });
    }

    public static byte[] cash(CashStatisticsVO data) throws IOException {
        String fields = ",申请数,申请金额（元）,通过数,通过金额（元）";
        return build(w -> {
            sheet(w, "部门", "部门" + fields, data.getDeptStats(),
                    r -> new Object[]{r.getDeptName(), r.getApplyCount(), r.getApplyAmount(), r.getApprovedCount(), r.getApprovedAmount()});
            sheet(w, "月份", "月份" + fields, data.getMonthStats(),
                    r -> new Object[]{r.getMonth(), r.getApplyCount(), r.getApplyAmount(), r.getApprovedCount(), r.getApprovedAmount()});
        });
    }

    public static byte[] efficiency(List<EfficiencyRow> rows) throws IOException {
        return build(w -> sheet(w, "审批效率", "完成日期,业务,审批节点,处理次数,平均耗时（秒）,24小时内完成次数,驳回次数",
                rows, r -> new Object[]{r.getDay(), "business_trip".equals(r.getBusinessType()) ? "出差" : "备用金",
                        r.getNodeName(), r.getCompleted(), r.getDurationMs() / 1000.0 / r.getCompleted(),
                        r.getWithinDay(), r.getRejected()}));
    }

    private static byte[] build(Consumer<Workbook> writer) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            writer.accept(workbook);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private static <T> void sheet(Workbook book, String name, String labels, List<T> rows, Function<T, Object[]> values) {
        Sheet sheet = book.createSheet(name);
        String[] fields = labels.split(",");
        CellStyle heading = book.createCellStyle();
        heading.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font = book.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        heading.setFont(font);
        CellStyle decimal = book.createCellStyle();
        decimal.setDataFormat(book.createDataFormat().getFormat("#,##0.00"));
        Row header = sheet.createRow(0);
        header.setHeightInPoints(24);
        for (int i = 0; i < fields.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(fields[i]);
            cell.setCellStyle(heading);
            sheet.setColumnWidth(i, 24 * 256);
        }
        int index = 0;
        for (T item : rows) {
            Row row = sheet.createRow(++index);
            Object[] data = values.apply(item);
            for (int i = 0; i < data.length; i++) {
                Cell cell = row.createCell(i);
                if (data[i] instanceof Number number) {
                    cell.setCellValue(number.doubleValue());
                    if (!(number instanceof Long)) cell.setCellStyle(decimal);
                } else if (data[i] != null) {
                    cell.setCellValue(data[i].toString());
                }
            }
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, index, 0, fields.length - 1));
    }
}
