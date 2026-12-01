package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * ClassName: AdminOrderDTO
 * Description: 管理端订单列表查询参数
 * Author: SuperXia
 * Datetime :2026/12/1 18:13
 * Version:1.0
 */
@Data
@Schema(description = "管理端订单列表查询参数")
public class AdminOrderDTO {

    @Schema(description = "订单状态：0待支付 1待接诊 2问诊中 3已完成 4~8各种关闭，不传则全部", example = "3")
    @Min(value = 0, message = "状态不能小于0")
    @Max(value = 8, message = "状态不能大于8")
    private Integer status;

    @Schema(description = "患者姓名（模糊匹配真实姓名或用户名），不传则不过滤", example = "张三")
    @Size(max = 20, message = "患者姓名不能超过20个字符")
    private String patientName;

    @Schema(description = "医生姓名（模糊匹配真实姓名或用户名），不传则不过滤", example = "李四")
    @Size(max = 20, message = "医生姓名不能超过20个字符")
    private String doctorName;

    @Schema(description = "开始日期（含当天），格式 yyyy-MM-dd", example = "2026-12-01")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @Schema(description = "结束日期（含当天），格式 yyyy-MM-dd", example = "2026-12-31")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @Schema(description = "页码，默认1", example = "1")
    @Min(value = 1, message = "页码必须 ≥ 1")
    private int pageNum = 1;

    @Schema(description = "每页条数，默认10，最大50", example = "10")
    @Min(value = 1, message = "每页至少1条")
    @Max(value = 50, message = "每页最多50条")
    private int pageSize = 10;
}