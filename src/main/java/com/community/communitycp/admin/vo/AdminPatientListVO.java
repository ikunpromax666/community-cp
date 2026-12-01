package com.community.communitycp.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ClassName: AdminPatientListVO
 * Description: 管理端患者列表条目（手机号脱敏）
 * Author: SuperXia
 * Datetime :2026/12/1 18:00
 * Version:1.0
 */
@Data
@Schema(description = "患者列表条目")
public class AdminPatientListVO {

    @Schema(description = "用户ID（字符串，避免前端JS精度丢失）", example = "2001")
    private String userId;

    @Schema(description = "登录账号", example = "zhangsan")
    private String username;

    @Schema(description = "真实姓名，未实名时为 null", example = "张三")
    private String realName;

    @Schema(description = "手机号（脱敏显示）", example = "138****1234")
    private String phone;

    @Schema(description = "实名状态：0未实名 1已实名", example = "1")
    private Integer isAuth;

    @Schema(description = "账号创建时间")
    private LocalDateTime createTime;
}
