package com.community.communitycp.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ClassName: AdminDoctorVO
 * Description:
 * Author: SuperXia
 * Datetime :2026/11/30 16:57
 * Version:1.0
 */
@Data
@Schema(description = "管理端医生列表项")
public class AdminDoctorVO {

    @Schema(description = "医生用户ID（字符串，避免前端精度丢失）", example = "3001")
    private String userId;

    @Schema(description = "登录账号，账号已注销时返回固定文案", example = "doctor01")
    private String userName;

    @Schema(description = "真实姓名，未实名认证时为 null", example = "张三")
    private String realName;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "科室ID（字符串，避免前端精度丢失）", example = "1")
    private String deptId;

    @Schema(description = "科室名称，科室已下线时带「（已下线）」后缀", example = "内科")
    private String deptName;

    @Schema(description = "职称", example = "主任医师")
    private String title;

    @Schema(description = "问诊价格", example = "50.00")
    private BigDecimal consultPrice;

    @Schema(description = "在线状态：0=离线，1=在线", example = "1")
    private Integer onlineStatus;

    @Schema(description = "问诊状态：0=忙碌，1=空闲", example = "1")
    private Integer consultStatus;

    @Schema(description = "平均评分", example = "4.80")
    private BigDecimal ratingAvg;

    @Schema(description = "评价数量", example = "26")
    private Integer ratingCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
