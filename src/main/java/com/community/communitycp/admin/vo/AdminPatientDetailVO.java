package com.community.communitycp.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * ClassName: AdminPatientDetailVO
 * Description: 管理端患者详情（管理员权限下手机号 / 身份证号明文返回，用于补录和排查）
 * Author: SuperXia
 * Datetime :2026/12/1 18:00
 * Version:1.0
 */
@Data
@Schema(description = "患者详情")
public class AdminPatientDetailVO {

    @Schema(description = "用户ID（字符串，避免前端JS精度丢失）", example = "2001")
    private String userId;

    @Schema(description = "登录账号", example = "zhangsan")
    private String username;

    @Schema(description = "真实姓名，未实名时为 null", example = "张三")
    private String realName;

    @Schema(description = "头像URL", example = "https://xxx/avatar.jpg")
    private String avatar;

    @Schema(description = "手机号（管理员权限明文返回）", example = "13800138000")
    private String phone;

    @Schema(description = "身份证号（管理员权限明文返回）", example = "110101199001011234")
    private String idCard;

    @Schema(description = "实名状态：0未实名 1已实名", example = "1")
    private Integer isAuth;

    @Schema(description = "账号创建时间")
    private LocalDateTime createTime;
}
