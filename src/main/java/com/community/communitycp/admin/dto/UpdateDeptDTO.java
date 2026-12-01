package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ClassName: UpdateDeptDTO
 * Description: 修改科室参数（除 id 外均为可选，不传 = 不修改）
 * Author: SuperXia
 * Datetime :2026/11/29 18:32
 * Version:1.0
 */
@Data
public class UpdateDeptDTO {

    @Schema(description = "科室ID（19位雪花ID请以字符串形式传递，避免前端丢精度）", example = "1001")
    @NotNull(message = "科室ID不能为空")
    @Positive(message = "科室ID必须大于0")
    private Long id;

    @Schema(description = "科室名称，2~20个字符", example = "内科")
    @Size(min = 2, max = 20, message = "科室名称长度必须在2~20个字符之间")
    @Pattern(regexp = ".*\\S.*", message = "科室名称不能为空白")
    private String name;

    @Schema(description = "科室简介，最多200个字符；清空请传空字符串", example = "诊治呼吸系统、消化系统等内科常见疾病")
    @Size(max = 200, message = "科室介绍不能超过200个字符")
    private String intro;

    @Schema(description = "排序，越小越靠前", example = "1")
    @Min(value = 0, message = "排序不能小于0")
    private Integer sort;

    @Schema(description = "状态：0=停用，1=启用", example = "1")
    @Min(value = 0, message = "状态必须为0或1")
    @Max(value = 1, message = "状态必须为0或1")
    private Integer status;
}
