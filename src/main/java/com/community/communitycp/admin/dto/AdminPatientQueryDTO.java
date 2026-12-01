package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ClassName: AdminPatientQueryDTO
 * Description: 管理端患者列表查询参数（role=1 的 user）
 * Author: SuperXia
 * Datetime :2026/12/1 18:00
 * Version:1.0
 */
@Data
@Schema(description = "患者列表查询参数")
public class AdminPatientQueryDTO {

    @Schema(description = "关键词（用户名/真实姓名/手机号），模糊匹配", example = "张")
    @Size(max = 20, message = "关键词长度不能超过20个字符")
    private String keyword;

    @Schema(description = "实名状态：0未实名 1已实名，不传则全部", example = "1")
    @Min(value = 0, message = "实名状态只能是0或1")
    @Max(value = 1, message = "实名状态只能是0或1")
    private Integer isAuth;

    @Schema(description = "页码，默认1", example = "1")
    @Min(value = 1, message = "页码必须 ≥ 1")
    private int pageNum = 1;

    @Schema(description = "每页条数，默认10，最大50", example = "10")
    @Min(value = 1, message = "每页至少1条")
    @Max(value = 50, message = "每页最多50条")
    private int pageSize = 10;
}
