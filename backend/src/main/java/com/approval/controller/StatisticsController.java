package com.approval.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.approval.common.result.Result;
import com.approval.service.StatisticsService;
import com.approval.util.StatisticsWorkbook;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.io.IOException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 统计分析控制器
 */
@Tag(name = "统计分析")
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {
    
    private final StatisticsService statisticsService;

    @GetMapping("/monthly-trips")
    public Result<?> monthlyTrips() {
        return Result.success(statisticsService.monthlyTrips());
    }

    @SaCheckPermission("statistics_efficiency")
    @GetMapping("/efficiency")
    public Result<?> efficiency(@RequestParam(defaultValue = "30") int days) {
        return Result.success(statisticsService.efficiency(days));
    }
    
    /**
     * 出差统计
     */
    @Operation(summary = "出差统计")
    @SaCheckPermission("statistics_business_trip")
    @GetMapping("/business-trip")
    public Result<?> getTripStatistics(@RequestParam(required = false) String startDate,
                                       @RequestParam(required = false) String endDate) {
        return Result.success(statisticsService.getTripStatistics(startDate, endDate));
    }
    
    /**
     * 备用金统计
     */
    @Operation(summary = "备用金统计")
    @SaCheckPermission("statistics_petty_cash")
    @GetMapping("/petty-cash")
    public Result<?> getCashStatistics(@RequestParam(required = false) String startDate,
                                       @RequestParam(required = false) String endDate) {
        return Result.success(statisticsService.getCashStatistics(startDate, endDate));
    }

    @SaCheckPermission("statistics_business_trip")
    @GetMapping("/business-trip/export")
    public ResponseEntity<byte[]> exportTrips(@RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate) throws IOException {
        return excel(StatisticsWorkbook.trips(statisticsService.getTripStatistics(startDate, endDate)));
    }

    @SaCheckPermission("statistics_petty_cash")
    @GetMapping("/petty-cash/export")
    public ResponseEntity<byte[]> exportCash(@RequestParam(required = false) String startDate,
                                             @RequestParam(required = false) String endDate) throws IOException {
        return excel(StatisticsWorkbook.cash(statisticsService.getCashStatistics(startDate, endDate)));
    }

    @SaCheckPermission("statistics_efficiency")
    @GetMapping("/efficiency/export")
    public ResponseEntity<byte[]> exportEfficiency(@RequestParam(defaultValue = "30") int days,
                                                    @RequestParam(defaultValue = "all") String type) throws IOException {
        var rows = statisticsService.efficiency(days).stream()
                .filter(r -> "all".equals(type) || type.equals(r.getBusinessType())).toList();
        return excel(StatisticsWorkbook.efficiency(rows));
    }

    private ResponseEntity<byte[]> excel(byte[] data) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(data);
    }
}
