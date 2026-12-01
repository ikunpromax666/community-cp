package com.community.communitycp.admin.controller;

import com.community.communitycp.admin.dto.*;
import com.community.communitycp.admin.service.AdminDeptService;
import com.community.communitycp.admin.service.AdminDoctorService;
import com.community.communitycp.admin.service.AdminOrderService;
import com.community.communitycp.admin.service.AdminPatientService;
import com.community.communitycp.admin.vo.*;
import com.community.communitycp.common.constant.UserRoleConstant;
import com.community.communitycp.common.core.PageResult;
import com.community.communitycp.common.core.Result;
import com.community.communitycp.common.web.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@Tag(name = "管理员接口")
@RequiredArgsConstructor
public class AdminController {

    private final AdminDeptService adminDeptService;

    private final AdminDoctorService adminDoctorService;

    private final AdminPatientService adminPatientService;

    private final AdminOrderService adminOrderService;
    @GetMapping("/dept/list")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "获取科室列表（含停用，可按状态筛选）")
    public Result<PageResult<AdminDeptVO>> getDeptList(@Valid AdminDeptQueryDTO queryDTO) {
        return Result.success(adminDeptService.getDeptList(queryDTO));
    }

    @PostMapping("/dept")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "新增科室")
    public Result<Void> addDept(@Valid @RequestBody AddDeptDTO deptDTO) {
        adminDeptService.addDept(deptDTO);
        return Result.success();
    }

    @PutMapping("/dept")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "更新科室")
    public Result<Void> updateDept(@Valid @RequestBody UpdateDeptDTO deptDTO) {
        adminDeptService.updateDept(deptDTO);
        return Result.success();
    }

    @DeleteMapping("/dept/{id}")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "删除科室")
    public Result<Void> deleteDept(@PathVariable Long id) {
        adminDeptService.deleteDept(id);
        return Result.success();
    }

    @GetMapping("/doctor/list")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "获取医生列表（含停用，可按状态筛选）")
    public Result<PageResult<AdminDoctorVO>> getDoctorList(@Valid AdminDoctorQueryDTO queryDTO) {
        return Result.success(adminDoctorService.getDoctorList(queryDTO));
    }

    @PostMapping("/doctor")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "新增医生")
    public Result<AdminAddDoctorVO> addDoctor(@Valid @RequestBody AdminAddDoctorDTO dto) {
        return Result.success(adminDoctorService.addDoctor(dto));
    }

    @PutMapping("/doctor")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "修改医生信息")
    public Result<Void> updateDoctor(@Valid @RequestBody UpdateDoctorDTO dto) {
        adminDoctorService.updateDoctor(dto);
        return Result.success();
    }

    @DeleteMapping("/doctor/{id}")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "删除医生")
    public Result<Void> deleteDoctor(@PathVariable Long id) {
        adminDoctorService.deleteDoctor(id);
        return Result.success();
    }

    @GetMapping("/patient/list")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "患者列表（role=1，支持关键词/实名状态筛选）")
    public Result<PageResult<AdminPatientListVO>> getPatientList(@Valid AdminPatientQueryDTO queryDTO) {
        return Result.success(adminPatientService.getPatientList(queryDTO));
    }

    @GetMapping("/patient/{id}")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "患者详情")
    public Result<AdminPatientDetailVO> getPatientDetail(@PathVariable Long id) {
        return Result.success(adminPatientService.getPatientDetail(id));
    }

    @PutMapping("/patient")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "修改患者信息")
    public Result<Void> updatePatient(@Valid @RequestBody UpdatePatientDTO dto) {
        adminPatientService.updatePatient(dto);
        return Result.success();
    }

    @DeleteMapping("/patient/{id}")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "删除患者")
    public Result<Void> deletePatient(@PathVariable Long id) {
        adminPatientService.deletePatient(id);
        return Result.success();
    }

    @GetMapping("/order/list")
    @RequireRole(UserRoleConstant.ADMIN)
    @Operation(summary = "订单列表（可按状态/患者姓名/医生姓名/下单日期筛选）")
    public Result<PageResult<AdminOrderVO>> getOrderList(@Valid AdminOrderDTO queryDTO) {
        return Result.success(adminOrderService.getOrderList(queryDTO));
    }
}
