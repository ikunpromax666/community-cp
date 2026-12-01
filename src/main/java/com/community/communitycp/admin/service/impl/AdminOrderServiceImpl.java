package com.community.communitycp.admin.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.communitycp.admin.dto.AdminOrderDTO;
import com.community.communitycp.admin.service.AdminOrderService;
import com.community.communitycp.admin.vo.AdminOrderVO;
import com.community.communitycp.common.constant.OrderStatusConstant;
import com.community.communitycp.common.core.BizException;
import com.community.communitycp.common.core.PageResult;
import com.community.communitycp.common.core.ResultCode;
import com.community.communitycp.doctor.entity.Department;
import com.community.communitycp.doctor.mapper.DepartmentMapper;
import com.community.communitycp.order.entity.ConsultationOrder;
import com.community.communitycp.order.mapper.ConsultationOrderMapper;
import com.community.communitycp.user.entity.User;
import com.community.communitycp.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 管理端订单服务实现
 */
@Service
@RequiredArgsConstructor
public class AdminOrderServiceImpl implements AdminOrderService {

    private final ConsultationOrderMapper orderMapper;
    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;

    @Override
    public PageResult<AdminOrderVO> getOrderList(AdminOrderDTO queryDTO) {
        // 1. 日期区间转成 [开始日 00:00:00, 结束日次日 00:00:00)
        //    用「< 次日零点」而不是「<= 当天 23:59:59」，避免漏掉 23:59:59.xxx 的订单
        LocalDateTime startTime = queryDTO.getStartDate() == null
                ? null : queryDTO.getStartDate().atStartOfDay();
        LocalDateTime endTime = queryDTO.getEndDate() == null
                ? null : queryDTO.getEndDate().plusDays(1).atStartOfDay();
        if (startTime != null && endTime != null && !startTime.isBefore(endTime)) {
            throw new BizException(ResultCode.PARAM_ERROR, "开始日期不能晚于结束日期");
        }

        // 2. 姓名空白串归一成 null，等于不筛选
        String patientName = trimToNull(queryDTO.getPatientName());
        String doctorName = trimToNull(queryDTO.getDoctorName());

        // 3. 姓名条件必须和分页在同一条 SQL 里：先过滤后分页，total 才准
        IPage<ConsultationOrder> page = orderMapper.selectAdminOrderPage(
                new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()),
                queryDTO.getStatus(), patientName, doctorName, startTime, endTime);

        List<ConsultationOrder> orders = page.getRecords();

        // 4. 患者和医生都是 user.id，合并去重后一次批量查，避免两条 IN 或逐条查
        Set<Long> userIdSet = new LinkedHashSet<>(orders.size() * 2);
        Set<Long> deptIdSet = new LinkedHashSet<>(orders.size());
        for (ConsultationOrder order : orders) {
            userIdSet.add(order.getPatientId());
            userIdSet.add(order.getDoctorId());
            deptIdSet.add(order.getDeptId());
        }

        Map<Long, User> userMap = new HashMap<>();
        if (!userIdSet.isEmpty()) {
            for (User user : userMapper.selectByIds(userIdSet)) {
                userMap.put(user.getId(), user);
            }
        }

        // 科室可能已被逻辑删除，必须用绕过 @TableLogic 的批量查询，否则历史订单的科室名会变 null
        Map<Long, Department> deptMap = new HashMap<>();
        if (!deptIdSet.isEmpty()) {
            for (Department dept : departmentMapper.selectBatchIdsIncludeDeleted(deptIdSet)) {
                deptMap.put(dept.getId(), dept);
            }
        }

        // 5. 组装 VO
        List<AdminOrderVO> voList = new ArrayList<>(orders.size());
        for (ConsultationOrder order : orders) {
            AdminOrderVO vo = new AdminOrderVO();
            vo.setOrderId(String.valueOf(order.getId()));
            vo.setOrderNo(order.getOrderNo());
            vo.setPatientName(displayName(userMap.get(order.getPatientId())));
            vo.setDoctorName(displayName(userMap.get(order.getDoctorId())));
            vo.setDeptName(deptDisplayName(deptMap.get(order.getDeptId())));
            vo.setOrderStatus(order.getOrderStatus());
            vo.setOrderStatusName(OrderStatusConstant.getName(order.getOrderStatus()));
            vo.setAmount(order.getAmount());
            vo.setPayTime(order.getPayTime());
            vo.setFinishTime(order.getFinishTime());
            vo.setCreateTime(order.getCreateTime());
            voList.add(vo);
        }

        PageResult<AdminOrderVO> result = new PageResult<>();
        result.setRecords(voList);
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        return result;
    }

    /**
     * 姓名展示：用户已注销 → 固定文案；未实名（real_name 为空）→ 回退用户名
     * 之所以回退用户名，是因为搜索条件也覆盖了 username，保证「搜到的就是看到的」
     */
    private String displayName(User user) {
        if (user == null) {
            return "账号已注销";
        }
        if (user.getRealName() != null && !user.getRealName().isEmpty()) {
            return user.getRealName();
        }
        return user.getUsername();
    }

    /**
     * 科室名展示：已逻辑删除的科室降级为「名称（已下线）」
     */
    private String deptDisplayName(Department dept) {
        if (dept == null) {
            return null;
        }
        if (dept.getIsDeleted() != null && dept.getIsDeleted() == 1) {
            return dept.getName() + "（已下线）";
        }
        return dept.getName();
    }

    /**
     * 空白串归一成 null，避免拼 LIKE '%%' 白跑
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}