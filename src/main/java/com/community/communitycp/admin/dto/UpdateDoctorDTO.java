package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * ClassName: UpdateDoctorDTO
 * Description: 管理端修改医生参数（主键是医生 user.id，不可修改的账号字段不在此处）
 * Author: SuperXia
 * Datetime :2026/12/1 16:30
 * Version:1.0
 */
@Data
@Schema(description = "修改医生参数")
public class UpdateDoctorDTO {

    @Schema(description = "医生用户ID（主键）", example = "3001")
    @NotNull(message = "医生ID不能为空")
    private Long userId;

    @Schema(description = "真实姓名，不传则不修改", example = "张三")
    @Size(max = 20, message = "真实姓名不能超过20个字符")
    private String realName;

    @Schema(description = "科室ID，不传则不修改", example = "1001")
    private Long deptId;

    @Schema(description = "职称，不传则不修改", example = "主治医师")
    @Size(max = 20, message = "职称不能超过20个字符")
    private String title;

    @Schema(description = "擅长领域，不传则不修改", example = "高血压、糖尿病")
    @Size(max = 200, message = "擅长领域不能超过200个字符")
    private String specialty;

    @Schema(description = "问诊价格，不传则不修改", example = "50.00")
    @DecimalMin(value = "0", message = "问诊价格不能小于0")
    @Digits(integer = 8, fraction = 2, message = "问诊价格最多8位整数、2位小数")
    private BigDecimal consultPrice;

    @Schema(description = "在线状态，不传则不修改：0离线 1在线", example = "1")
    @Min(value = 0, message = "在线状态只能是0或1")
    @Max(value = 1, message = "在线状态只能是0或1")
    private Integer onlineStatus;
}
