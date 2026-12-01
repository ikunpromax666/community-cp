package com.community.communitycp.admin.service;

import com.community.communitycp.admin.dto.AdminPatientQueryDTO;
import com.community.communitycp.admin.dto.UpdatePatientDTO;
import com.community.communitycp.admin.vo.AdminPatientDetailVO;
import com.community.communitycp.admin.vo.AdminPatientListVO;
import com.community.communitycp.common.core.PageResult;

/**
 * 管理端患者服务
 */
public interface AdminPatientService {

    /**
     * 患者列表（role=1 的 user，支持关键词/实名状态筛选）
     */
    PageResult<AdminPatientListVO> getPatientList(AdminPatientQueryDTO queryDTO);

    /**
     * 患者详情（管理员权限下手机号/身份证号明文返回）
     *
     * @param userId 患者用户ID
     */
    AdminPatientDetailVO getPatientDetail(Long userId);

    /**
     * 修改患者信息（不传的字段不修改）
     */
    void updatePatient(UpdatePatientDTO dto);

    /**
     * 删除患者（软删 user；有进行中的订单时阻塞）
     *
     * @param userId 患者用户ID
     */
    void deletePatient(Long userId);
}
