package com.community.communitycp.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 管理端列表通用查询参数
 */
@Data
public class AdminDeptQueryDTO {

    @Schema(description = "页码，从1开始", example = "1")
    @Min(value = 1, message = "页码从1开始")
    private int pageNum = 1;

    @Schema(description = "每页条数，1~50", example = "10")
    @Min(value = 1, message = "每页至少1条")
    @Max(value = 50, message = "每页最多50条")
    private int pageSize = 10;

    @Schema(description = "状态筛选：1=启用，0=停用，不传=全部")
    @Min(value = 0, message = "状态只能是0或1")
    @Max(value = 1, message = "状态只能是0或1")
    private Integer status;
}
