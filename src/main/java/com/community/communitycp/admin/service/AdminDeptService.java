package com.community.communitycp.admin.service;

import com.community.communitycp.admin.dto.AddDeptDTO;
import com.community.communitycp.admin.dto.AdminDeptQueryDTO;
import com.community.communitycp.admin.dto.UpdateDeptDTO;
import com.community.communitycp.admin.vo.AdminDeptVO;
import com.community.communitycp.common.core.PageResult;

/**
 * 管理端科室服务
 */
public interface AdminDeptService {

    /**
     * 科室列表（管理端，含停用科室，按 sort 升序）
     *
     * @param queryDTO 分页与状态筛选参数
     */
    PageResult<AdminDeptVO> getDeptList(AdminDeptQueryDTO queryDTO);

    /**
     * 新增科室（名称唯一，默认启用）
     *
     * @param deptDTO 科室名称、简介、排序
     */
    void addDept(AddDeptDTO deptDTO);

    /**
     * 修改科室（除 id 外均为可选，不传 = 不修改；名称需唯一）
     *
     * @param deptDTO 科室ID与待修改字段
     */
    void updateDept(UpdateDeptDTO deptDTO);

    void deleteDept(Long id);
}
