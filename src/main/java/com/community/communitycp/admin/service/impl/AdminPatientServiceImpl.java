package com.community.communitycp.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.communitycp.admin.dto.AdminPatientQueryDTO;
import com.community.communitycp.admin.dto.UpdatePatientDTO;
import com.community.communitycp.admin.service.AdminPatientService;
import com.community.communitycp.admin.vo.AdminPatientDetailVO;
import com.community.communitycp.admin.vo.AdminPatientListVO;
import com.community.communitycp.common.constant.OrderStatusConstant;
import com.community.communitycp.common.constant.RedisKeyConstant;
import com.community.communitycp.common.constant.UserRoleConstant;
import com.community.communitycp.common.core.BizException;
import com.community.communitycp.common.core.PageResult;
import com.community.communitycp.common.core.ResultCode;
import com.community.communitycp.common.redis.RedisService;
import com.community.communitycp.order.entity.ConsultationOrder;
import com.community.communitycp.order.mapper.ConsultationOrderMapper;
import com.community.communitycp.user.entity.User;
import com.community.communitycp.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端患者服务实现
 * <p>
 * 患者没有独立的扩展表（不像医生有 doctor 表），所有字段都在 user 表上，
 * 因此 keyword 搜索直接用 MyBatis-Plus 原生 Wrapper，三个条件（username / realName / phone）都能一次查完。
 */
@Service
@RequiredArgsConstructor
public class AdminPatientServiceImpl implements AdminPatientService {

    private final UserMapper userMapper;
    private final ConsultationOrderMapper orderMapper;
    private final RedisService redisService;

    @Override
    public PageResult<AdminPatientListVO> getPatientList(AdminPatientQueryDTO queryDTO) {
        // keyword 空白串归一成 null，避免拼 LIKE '%%' 白跑
        String keyword = queryDTO.getKeyword();
        if (keyword != null) {
            keyword = keyword.trim();
            if (keyword.isEmpty()) {
                keyword = null;
            }
        }
        // 必须用 final 变量接一次，否则 .and(keyword != null, w -> w.like(...)) 里的 lambda 会因
        // 无法引用"被重新赋值过的 keyword"而编译失败（Java 要求 lambda 引用的外部变量必须 effectively final）
        final String kw = keyword;

        // 所有条件都在 user 表，直接用 LambdaQueryWrapper 组合，按创建时间倒序 + 主键兜底
        IPage<User> page = userMapper.selectPage(
                new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize()),
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, UserRoleConstant.PATIENT)
                        .eq(queryDTO.getIsAuth() != null, User::getIsAuth, queryDTO.getIsAuth())
                        .and(kw != null, w -> w
                                .like(User::getUsername, kw)
                                .or()
                                .like(User::getRealName, kw)
                                .or()
                                .like(User::getPhone, kw))
                        .orderByDesc(User::getCreateTime)
                        .orderByAsc(User::getId)
        );

        List<AdminPatientListVO> vos = new ArrayList<>();
        for (User u : page.getRecords()) {
            AdminPatientListVO vo = new AdminPatientListVO();
            vo.setUserId(String.valueOf(u.getId()));
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setPhone(maskPhone(u.getPhone()));
            vo.setIsAuth(u.getIsAuth());
            vo.setCreateTime(u.getCreateTime());
            vos.add(vo);
        }

        PageResult<AdminPatientListVO> result = new PageResult<>();
        result.setRecords(vos);
        result.setTotal(page.getTotal());
        result.setPages(page.getPages());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        return result;
    }

    @Override
    public AdminPatientDetailVO getPatientDetail(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null || user.getRole() != UserRoleConstant.PATIENT) {
            throw new BizException(ResultCode.PATIENT_NOT_FOUND);
        }

        AdminPatientDetailVO vo = new AdminPatientDetailVO();
        vo.setUserId(String.valueOf(user.getId()));
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setAvatar(user.getAvatar());
        // 管理员权限下手机号和身份证号明文返回，用于补录/排查
        vo.setPhone(user.getPhone());
        vo.setIdCard(user.getIdCard());
        vo.setIsAuth(user.getIsAuth());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    @Override
    public void updatePatient(UpdatePatientDTO dto) {
        Long userId = dto.getUserId();

        // 1. 存在性 + 角色校验（只允许改患者，不能把管理员/医生也误当成患者）
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null || user.getRole() != UserRoleConstant.PATIENT) {
            throw new BizException(ResultCode.PATIENT_NOT_FOUND);
        }

        // 2. 改手机号要先查唯一性（phone 列有唯一索引，先查给出明确错误码）
        //    必须包含已注销账号，否则查重通过、insert/update 时撞唯一索引变 500
        if (dto.getPhone() != null && !dto.getPhone().equals(user.getPhone())) {
            User dup = userMapper.selectByPhoneIncludeDeleted(dto.getPhone());
            if (dup != null) {
                throw new BizException(ResultCode.PHONE_EXISTS);
            }
        }

        // 3. updateById 忽略 null 字段，天然满足"不传 = 不修改"
        User patch = new User();
        patch.setId(userId);
        patch.setRealName(dto.getRealName());
        patch.setPhone(dto.getPhone());
        patch.setIsAuth(dto.getIsAuth());
        userMapper.updateById(patch);

        // 患者没有列表缓存，但可能在登录态；手机号变更后旧 token 里还是老信息，清一下最稳妥
        redisService.delete(RedisKeyConstant.loginTokenKey(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePatient(Long userId) {
        // 1. user 存在且确实是患者
        User user = userMapper.selectById(userId);
        if (user == null || user.getRole() == null || user.getRole() != UserRoleConstant.PATIENT) {
            throw new BizException(ResultCode.PATIENT_NOT_FOUND);
        }

        // 2. 有进行中的订单就阻塞（0 待支付 / 1 待接诊 / 2 问诊中）
        Long activeCount = orderMapper.selectCount(
                new LambdaQueryWrapper<ConsultationOrder>()
                        .eq(ConsultationOrder::getPatientId, userId)
                        .in(ConsultationOrder::getOrderStatus,
                                OrderStatusConstant.PENDING_PAY,
                                OrderStatusConstant.PENDING_ACCEPT,
                                OrderStatusConstant.IN_PROGRESS));
        if (activeCount > 0) {
            throw new BizException(ResultCode.PATIENT_HAS_ACTIVE_ORDER);
        }

        // 3. 软删：MyBatis-Plus deleteById 交给 @TableLogic 自动把 is_deleted 设为 1
        int rows = userMapper.deleteById(userId);
        if (rows == 0) {
            throw new BizException(ResultCode.PATIENT_NOT_FOUND);
        }

        // 4. 清登录态，防止已删账号继续操作
        redisService.delete(RedisKeyConstant.loginTokenKey(userId));
    }

    /**
     * 手机号脱敏：138****1234；null 原样返回，避免 NPE
     */
    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
