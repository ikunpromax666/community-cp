package com.community.communitycp.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ClassName: AdminDeptVO
 * Description: 管理端科室列表项
 * Author: SuperXia
 * Datetime :2026/11/29 16:32
 * Version:1.0
 */
@Data
public class AdminDeptVO {

    /** 部门ID（String，避免雪花ID在前端丢精度） */
    @Schema(description = "部门ID", example = "1001")
    private String id;

    /** 部门名称 */
    @Schema(description = "部门名称", example = "内科")
    private String name;

    /** 部门简介 */
    @Schema(description = "部门简介", example = "诊治呼吸系统、消化系统等内科常见疾病")
    private String intro;

    /** 排序 */
    @Schema(description = "排序，越小越靠前", example = "1")
    private Integer sort;

    /** 状态：0=停用，1=启用 */
    @Schema(description = "状态：0=停用，1=启用", example = "1")
    private Integer status;

    /** 创建时间 */
    @Schema(description = "创建时间", example = "2026-11-02 14:43:06")
    private LocalDateTime createTime;
}
