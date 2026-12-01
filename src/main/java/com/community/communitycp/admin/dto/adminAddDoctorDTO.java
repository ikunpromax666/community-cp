package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * ClassName: AdminAddDoctorDTO
 * Description: 管理端新增医生参数
 * Author: SuperXia
 * Datetime :2026/12/1 14:05
 * Version:1.0
 */
@Data
@Schema(description = "新增医生参数")
public class AdminAddDoctorDTO {

    @Schema(description = "登录账号，4~20个字符，全局唯一", example = "doctor06")
    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度为4-20位")
    private String username;

    @Schema(description = "初始密码，6~20个字符", example = "123456")
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度为6-20位")
    private String password;

    @Schema(description = "真实姓名，可后补", example = "张三")
    @Size(max = 20, message = "真实姓名不能超过20个字符")
    private String realName;

    @Schema(description = "手机号，全局唯一", example = "13800138000")
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "科室ID", example = "1001")
    @NotNull(message = "科室ID不能为空")
    private Long deptId;

    @Schema(description = "职称", example = "主治医师")
    @NotBlank(message = "职称不能为空")
    @Size(max = 20, message = "职称不能超过20个字符")
    private String title;

    @Schema(description = "擅长领域", example = "高血压、糖尿病等慢性病管理")
    @NotBlank(message = "擅长领域不能为空")
    @Size(max = 200, message = "擅长领域不能超过200个字符")
    private String specialty;

    @Schema(description = "问诊价格", example = "50.00")
    @NotNull(message = "问诊价格不能为空")
    @DecimalMin(value = "0", message = "问诊价格不能小于0")
    @Digits(integer = 8, fraction = 2, message = "问诊价格最多8位整数、2位小数")
    private BigDecimal consultPrice;
}
