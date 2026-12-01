package com.community.communitycp.common.core;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // ===== 客户端错误 4xx =====

    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    AUTH_ERROR(406, "注册身份只能是用户或医生"),

    // ===== 登录模块 1xxx =====·
    USERNAME_EXISTS(1001, "用户名已存在"),
    USERNAME_OR_PASSWORD_ERROR(1002, "用户名或密码错误"),
    USER_NOT_FOUND(1003, "用户不存在"),
    USER_NOT_AUTH(1004, "用户未实名"),
    PHONE_EXISTS(1005, "手机号已存在"),
    PASSWORD_ERROR(1006, "密码错误"),
    TOKEN_KICKED_OUT(1007, "账号已在其他设备登录，请重新登录"),
    USER_AUTHED(1008, "用户已认证"),
    PASSWORD_NOT_MATCH(1009, "新密码与确认密码不一致"),
    DATA_CONFLICT(1010, "用户名或手机号已被占用（可能属于已注销账号）"),
    OLD_PASSWORD_ERROR(1011, "旧密码错误"),
    ID_CARD_EXISTS(1012, "该身份证号已被其他账号实名认证"),

    // ===== 医生模块 2xxx =====
    DOCTOR_NOT_FOUND(201, "医生不存在"),
    DOCTOR_OFFLINE(202, "医生当前不在线"),
    DOCTOR_BUSY(203, "医生正在问诊中，请稍后再试"),
    DOCTOR_HAS_ACTIVE_ORDER(204, "医生存在进行中的订单，暂不能删除"),

    // ===== 订单模块 3xxx =====
    ORDER_NOT_FOUND(301, "订单不存在"),
    ORDER_STATUS_ERROR(302, "订单状态异常"),
    ORDER_NOT_PAID(303, "订单未支付"),
    ORDER_ALREADY_PAID(304, "订单已支付"),
    ORDER_CLOSED(305, "订单已关闭"),
    ORDER_NOT_ACCEPTED(306, "订单未接诊"),
    ORDER_ALREADY_FINISHED(307, "订单已完成"),

    PAY_AMOUNT_ERROR(1301, "支付金额不一致"),
    PAY_RECORD_NOT_FOUND(1302, "支付流水不存在"),

    //
    CONSULTATION_ORDER_NOT_FOUND(1401, "问诊订单不存在"),
    CONSULT_FORM_NOT_FOUND(1404, "问诊表单不存在"),
    CONSULT_NOT_IN_PROGRESS(1402, "问诊未进行中"),


    DEPT_NOT_FOUND(1501, "科室不存在"),
    DEPT_NAME_EXISTS(1502, "科室名称已存在"),
    DEPT_HAS_DOCTOR(1503, "科室下有医生关联，不能删除"),
    FILE_UPLOAD_ERROR(1601, "文件上传失败"),
    CONSULTATION_ORDER_STATUS_ERROR(1602, "问诊订单状态异常"),
    PRESCRIPTION_NOT_FOUND(1603, "处方不存在"),
    MESSAGE_NOT_FOUND(1604, "消息不存在"),
    REVIEW_SUBMITTED(1605, "该订单已评价"),
    REVIEW_NOT_FOUND(1606, "评价不存在"),
    PATIENT_NOT_FOUND(1101, "患者不存在"),
    PATIENT_HAS_ACTIVE_ORDER(1102, "患者存在进行中的订单，暂不能删除"),
    USER_EXISTS(1608, "用户已存在");


    private final Integer code;
    private final String message;
}
