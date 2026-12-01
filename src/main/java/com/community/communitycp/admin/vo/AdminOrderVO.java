package com.community.communitycp.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ClassName: AdminOrderVO
 * Description: 管理端订单列表条目
 * Author: SuperXia
 * Datetime :2026/12/1 18:30
 * Version:1.0
 */
@Data
@Schema(description = "管理端订单列表条目")
public class AdminOrderVO {

    @Schema(description = "订单ID（字符串，避免前端JS精度丢失）", example = "1234567890123456789")
    private String orderId;

    @Schema(description = "业务订单号", example = "ORD202612011030001234")
    private String orderNo;

    @Schema(description = "患者姓名（未实名时回退为用户名，账号已注销时给固定文案）", example = "张三")
    private String patientName;

    @Schema(description = "医生姓名（未实名时回退为用户名，账号已注销时给固定文案）", example = "李四")
    private String doctorName;

    @Schema(description = "科室名称，科室已下线时带「（已下线）」后缀", example = "内科")
    private String deptName;

    @Schema(description = "订单状态", example = "3")
    private Integer orderStatus;

    @Schema(description = "订单状态中文名", example = "已完成")
    private String orderStatusName;

    @Schema(description = "问诊费用", example = "50.00")
    private BigDecimal amount;

    @Schema(description = "支付时间，未支付为 null")
    private LocalDateTime payTime;

    @Schema(description = "完成时间，未完成为 null")
    private LocalDateTime finishTime;

    @Schema(description = "下单时间")
    private LocalDateTime createTime;
}