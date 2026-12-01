package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * ClassName: AdminDoctorQueryDTO
 * Description: 管理端医生列表查询参数
 * Author: SuperXia
 * Datetime :2026/11/30 16:49
 * Version:1.0
 */
@Data
public class AdminDoctorQueryDTO {

    @Schema(description = "科室ID，不传=全部科室", example = "1001")
    private Long deptId;

    @Schema(description = "查询关键词（用户名/姓名/手机号），不传或传空串=不筛选", example = "赵")
    @Size(max = 20, message = "关键词长度不能超过20个字符")
    private String keyword;

    @Schema(description = "页码，从1开始", example = "1")
    @Min(value = 1, message = "页码从1开始")
    private int pageNum = 1;

    @Schema(description = "每页条数，1~50", example = "10")
    @Min(value = 1, message = "每页至少1条")
    @Max(value = 50, message = "每页最多50条")
    private int pageSize = 10;
}
