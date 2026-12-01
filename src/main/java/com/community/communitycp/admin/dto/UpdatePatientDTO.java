package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ClassName: UpdatePatientDTO
 * Description: 管理端修改患者信息（不传的字段不修改；账号字段 username/password 不在此处改）
 * Author: SuperXia
 * Datetime :2026/12/1 18:00
 * Version:1.0
 */
@Data
@Schema(description = "修改患者参数")
public class UpdatePatientDTO {

    @Schema(description = "患者用户ID（主键）", example = "2001")
    @NotNull(message = "患者ID不能为空")
    private Long userId;

    @Schema(description = "真实姓名，不传则不修改", example = "张三")
    @Size(max = 20, message = "真实姓名不能超过20个字符")
    private String realName;

    @Schema(description = "手机号，不传则不修改", example = "13800138000")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "实名状态，不传则不修改：0未实名 1已实名", example = "1")
    @Min(value = 0, message = "实名状态只能是0或1")
    @Max(value = 1, message = "实名状态只能是0或1")
    private Integer isAuth;
}
