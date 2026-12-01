package com.community.communitycp.admin.service;

import com.community.communitycp.admin.dto.AdminOrderDTO;
import com.community.communitycp.admin.vo.AdminOrderVO;
import com.community.communitycp.common.core.PageResult;

/**
 * 管理端订单服务
 */
public interface AdminOrderService {

    /**
     * 全部订单列表（支持状态 / 患者姓名 / 医生姓名 / 下单日期区间筛选）
     */
    PageResult<AdminOrderVO> getOrderList(AdminOrderDTO queryDTO);
}