package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ClassName: AddDeptDTO
 * Description: 新增科室参数
 * Author: SuperXia
 * Datetime :2026/11/29 17:50
 * Version:1.0
 */
@Data
public class AddDeptDTO {

    @Schema(description = "科室名称，2~20个字符", example = "内科")
    @NotBlank(message = "部门名称不能为空")
    @Size(min = 2, max = 20, message = "部门名称长度需在2~20个字符之间")
    private String name;

    @Schema(description = "科室简介，最多200个字符", example = "诊治呼吸系统、消化系统等内科常见疾病")
    @Size(max = 200, message = "部门介绍不能超过200个字符")
    private String intro;

    @Schema(description = "排序，越小越靠前，默认0", example = "1")
    @Min(value = 0, message = "排序不能小于0")
    private Integer sort;
}
