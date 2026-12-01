package com.community.communitycp.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.communitycp.admin.dto.AdminAddDoctorDTO;
import com.community.communitycp.admin.dto.AdminDoctorQueryDTO;
import com.community.communitycp.admin.dto.UpdateDoctorDTO;
import com.community.communitycp.admin.service.AdminDoctorService;
import com.community.communitycp.admin.vo.AdminAddDoctorVO;
import com.community.communitycp.admin.vo.AdminDoctorVO;
import com.community.communitycp.common.constant.OrderStatusConstant;
import com.community.communitycp.common.constant.RedisKeyConstant;
import com.community.communitycp.common.constant.UserRoleConstant;
import com.community.communitycp.common.core.BizException;
import com.community.communitycp.common.core.PageResult;
import com.community.communitycp.common.core.ResultCode;
import com.community.communitycp.common.redis.RedisService;
import com.community.communitycp.common.util.PasswordUtil;
import com.community.communitycp.doctor.entity.Department;
import com.community.communitycp.doctor.entity.Doctor;
import com.community.communitycp.doctor.mapper.DepartmentMapper;
import com.community.communitycp.doctor.mapper.DoctorMapper;
import com.community.communitycp.user.entity.User;
import com.community.communitycp.user.mapper.UserMapper;
import com.community.communitycp.order.entity.ConsultationOrder;
import com.community.communitycp.order.mapper.ConsultationOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminDoctorServiceImpl implements AdminDoctorService {

    private final DoctorMapper doctorMapper;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;
    private final RedisService redisService;
    private final ConsultationOrderMapper orderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminAddDoctorVO addDoctor(AdminAddDoctorDTO dto) {
        // 1. 唯一性校验：username / phone 在库里都有唯一索引，先查一次是为了给出明确的错误码
        Long usernameCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (usernameCount > 0) {
            throw new BizException(ResultCode.USERNAME_EXISTS);
        }

        Long phoneCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone()));
        if (phoneCount > 0) {
            throw new BizException(ResultCode.PHONE_EXISTS);
        }

        // 2. 科室必须存在且未被逻辑删除（selectById 已由 @TableLogic 追加 is_deleted = 0）
        Department dept = departmentMapper.selectById(dto.getDeptId());
        if (dept == null) {
            throw new BizException(ResultCode.DEPT_NOT_FOUND);
        }

        // 3. 先建账号：role=2 表示医生，未实名，密码必须加密后入库
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(PasswordUtil.encode(dto.getPassword()));
        user.setPhone(dto.getPhone());
        user.setRealName(dto.getRealName());
        user.setRole(UserRoleConstant.DOCTOR);
        user.setIsAuth(0);
        userMapper.insert(user);

        // 4. 再建医生扩展记录，user_id 与上一步的雪花 ID 是 1:1 关系
        //    新医生默认离线（等本人登录后自己切在线），评分从 5.00 起算，与表默认值保持一致
        Doctor doctor = new Doctor();
        doctor.setUserId(user.getId());
        doctor.setDeptId(dto.getDeptId());
        doctor.setTitle(dto.getTitle());
        doctor.setSpecialty(dto.getSpecialty());
        doctor.setConsultPrice(dto.getConsultPrice());
        doctor.setOnlineStatus(0);
        doctor.setConsultStatus(0);
        doctor.setRatingAvg(new BigDecimal("5.00"));
        doctor.setRatingCount(0);
        doctorMapper.insert(doctor);

        // 5. 先写库再删缓存：新医生会进入患者端"按科室查医生"的分页缓存，必须整段失效
        redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(dto.getDeptId()));

        // 6. 挂到 VO 前必须转字符串：雪花 ID 19 位，前端 JS 直接解析会丢精度
        AdminAddDoctorVO vo = new AdminAddDoctorVO();
        vo.setUserId(String.valueOf(user.getId()));
        return vo;
    }

    @Override
    public PageResult<AdminDoctorVO> getDoctorList(AdminDoctorQueryDTO queryDTO) {
        // 关键词只传空白串时按「不筛选」处理，避免 SQL 里拼出 LIKE '%%' 白跑一趟
        String keyword = queryDTO.getKeyword();
        if (keyword != null) {
            keyword = keyword.trim();
            if (keyword.isEmpty()) {
                keyword = null;
            }
        }

        // 1. 分页查医生：关键词在 user 表上，交给自定义 SQL 一起过滤（先过滤后分页）；
        //    评分默认值都是 5.00，用主键兜底保证翻页稳定
        IPage<Doctor> page = doctorMapper.selectAdminDoctorPage(
                new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()),
                queryDTO.getDeptId(),
                keyword
        );

        List<Doctor> doctors = page.getRecords();

        // 2. 收集 userId / deptId，去重后各批量查一次，避免 N+1
        Set<Long> userIdSet = new LinkedHashSet<>(doctors.size());
        Set<Long> deptIdSet = new LinkedHashSet<>(doctors.size());
        for (Doctor d : doctors) {
            userIdSet.add(d.getUserId());
            deptIdSet.add(d.getDeptId());
        }

        Map<Long, User> userMap = new HashMap<>();
        if (!userIdSet.isEmpty()) {
            for (User user : userMapper.selectByIds(userIdSet)) {
                userMap.put(user.getId(), user);
            }
        }

        // 科室用「含已删除」的查询，历史医生挂的科室被下线时也能展示名称
        Map<Long, Department> deptMap = new HashMap<>();
        if (!deptIdSet.isEmpty()) {
            for (Department dept : departmentMapper.selectBatchIdsIncludeDeleted(deptIdSet)) {
                deptMap.put(dept.getId(), dept);
            }
        }

        // 3. 组装 VO：账号/科室缺失时降级展示，不能让一条脏数据把整页打成 500
        List<AdminDoctorVO> vos = new ArrayList<>(doctors.size());
        for (Doctor d : doctors) {
            User user = userMap.get(d.getUserId());

            AdminDoctorVO vo = new AdminDoctorVO();
            vo.setUserId(d.getUserId() == null ? null : String.valueOf(d.getUserId()));
            vo.setUserName(user != null ? user.getUsername() : "账号已注销");
            vo.setRealName(user != null ? user.getRealName() : null);
            vo.setPhone(user != null ? user.getPhone() : null);
            vo.setDeptId(d.getDeptId() == null ? null : String.valueOf(d.getDeptId()));
            vo.setDeptName(deptDisplayName(deptMap.get(d.getDeptId())));
            vo.setTitle(d.getTitle());
            vo.setConsultPrice(d.getConsultPrice());
            vo.setOnlineStatus(d.getOnlineStatus());
            vo.setConsultStatus(d.getConsultStatus());
            vo.setRatingAvg(d.getRatingAvg());
            vo.setRatingCount(d.getRatingCount());
            vo.setCreateTime(d.getCreateTime());
            vos.add(vo);
        }

        // 4. 分页元信息从 IPage 拿，records 换成转好的 VO
        PageResult<AdminDoctorVO> result = new PageResult<>();
        result.setRecords(vos);
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDoctor(UpdateDoctorDTO dto) {
        Long userId = dto.getUserId();

        // 1. 存在性校验：先查 user 有没有，再查 doctor 扩展记录有没有
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null || user.getRole() != UserRoleConstant.DOCTOR) {
            throw new BizException(ResultCode.DOCTOR_NOT_FOUND);
        }
        Doctor doctor = doctorMapper.selectOne(
                new LambdaQueryWrapper<Doctor>().eq(Doctor::getUserId, userId));
        if (doctor == null) {
            throw new BizException(ResultCode.DOCTOR_NOT_FOUND);
        }

        // 2. 如果改了 deptId，新科室必须存在且未被逻辑删除
        Long oldDeptId = doctor.getDeptId();
        if (dto.getDeptId() != null) {
            Department dept = departmentMapper.selectById(dto.getDeptId());
            if (dept == null) {
                throw new BizException(ResultCode.DEPT_NOT_FOUND);
            }
        }

        // 3. 先更新 user 表的 realName（账号字段不在此处改，避免连锁影响登录/关联逻辑）
        //    updateById 忽略 null 字段，天然满足"不传 = 不修改"
        User uPatch = new User();
        uPatch.setId(userId);
        uPatch.setRealName(dto.getRealName());
        userMapper.updateById(uPatch);

        // 4. 再更新 doctor 扩展表
        Doctor dPatch = new Doctor();
        dPatch.setId(doctor.getId());
        dPatch.setDeptId(dto.getDeptId());
        dPatch.setTitle(dto.getTitle());
        dPatch.setSpecialty(dto.getSpecialty());
        dPatch.setConsultPrice(dto.getConsultPrice());
        dPatch.setOnlineStatus(dto.getOnlineStatus());
        doctorMapper.updateById(dPatch);

        // 5. 缓存失效：
        //    无论改没改 deptId，都要让这个医生的详情缓存失效
        redisService.delete(RedisKeyConstant.doctorDetailKey(userId));
        //    如果换了科室，旧科室和新科室的分页缓存都得清（列表里的医生身份变了）
        if (dto.getDeptId() != null && !dto.getDeptId().equals(oldDeptId)) {
            redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(oldDeptId));
            redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(dto.getDeptId()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDoctor(Long userId) {
        // 1. user 存在且确实是医生
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null || user.getRole() != UserRoleConstant.DOCTOR) {
            throw new BizException(ResultCode.DOCTOR_NOT_FOUND);
        }
        Doctor doctor = doctorMapper.selectOne(
                new LambdaQueryWrapper<Doctor>().eq(Doctor::getUserId, userId));
        if (doctor == null) {
            throw new BizException(ResultCode.DOCTOR_NOT_FOUND);
        }

        // 2. 有进行中的订单就阻塞（0待支付/1待接诊/2问诊中），防止删到问诊中途
        Long activeCount = orderMapper.selectCount(
                new LambdaQueryWrapper<ConsultationOrder>()
                        .eq(ConsultationOrder::getDoctorId, userId)
                        .in(ConsultationOrder::getOrderStatus,
                                OrderStatusConstant.PENDING_PAY,
                                OrderStatusConstant.PENDING_ACCEPT,
                                OrderStatusConstant.IN_PROGRESS));
        if (activeCount > 0) {
            throw new BizException(ResultCode.DOCTOR_HAS_ACTIVE_ORDER);
        }

        // 3. 软删：MyBatis-Plus 的 deleteById 会自动把 is_deleted 设为 1
        //    user 和 doctor 必须同事务，避免删了一个忘删另一个
        userMapper.deleteById(userId);
        int rows = doctorMapper.deleteById(doctor.getId());
        if (rows == 0) {
            throw new BizException(ResultCode.DOCTOR_NOT_FOUND);
        }

        // 4. 清登录态 + 清详情缓存 + 清原科室分页缓存前缀
        redisService.delete(RedisKeyConstant.loginTokenKey(userId));
        redisService.delete(RedisKeyConstant.doctorDetailKey(userId));
        redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(doctor.getDeptId()));
    }

    /**
     * 科室名展示：已逻辑删除的科室降级为「名称（已下线）」，查不到则给兜底文案
     */
    private String deptDisplayName(Department dept) {
        if (dept == null) {
            return "未知科室";
        }
        if (dept.getIsDeleted() != null && dept.getIsDeleted() == 1) {
            return dept.getName() + "（已下线）";
        }
        return dept.getName();
    }
}
