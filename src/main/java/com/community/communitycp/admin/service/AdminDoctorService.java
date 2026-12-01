package com.community.communitycp.admin.service;

import com.community.communitycp.admin.dto.AdminAddDoctorDTO;
import com.community.communitycp.admin.dto.AdminDoctorQueryDTO;
import com.community.communitycp.admin.dto.UpdateDoctorDTO;
import com.community.communitycp.admin.vo.AdminAddDoctorVO;
import com.community.communitycp.admin.vo.AdminDoctorVO;
import com.community.communitycp.common.core.PageResult;

/**
 * 管理端医生服务
 */
public interface AdminDoctorService {

    /**
     * 医生列表（管理端，含离线/问诊中医生，可按科室、关键词筛选）
     *
     * @param queryDTO 分页与筛选参数
     */
    PageResult<AdminDoctorVO> getDoctorList(AdminDoctorQueryDTO queryDTO);

    /**
     * 新增医生：同一事务内创建 user（role=2）和 doctor 记录
     *
     * @return 创建成功的医生用户ID（字符串，避免前端精度丢失）
     */
    AdminAddDoctorVO addDoctor(AdminAddDoctorDTO adminAddDoctorDTO);

    /**
     * 修改医生信息（不传的字段不修改）
     */
    void updateDoctor(UpdateDoctorDTO dto);

    /**
     * 删除医生（软删 user + doctor；有进行中订单时阻塞）
     *
     * @param userId 医生用户ID
     */
    void deleteDoctor(Long userId);
}
