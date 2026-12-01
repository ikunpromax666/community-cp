/**
 * com.community.communitycp.user.service.impl
 */
package com.community.communitycp.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.community.communitycp.common.constant.RedisKeyConstant;
import com.community.communitycp.common.constant.UserRoleConstant;
import com.community.communitycp.common.core.Result;
import com.community.communitycp.common.core.ResultCode;
import com.community.communitycp.common.redis.RedisService;
import com.community.communitycp.common.util.JwtUtil;
import com.community.communitycp.common.util.PasswordUtil;
import com.community.communitycp.common.web.UserContext;
import com.community.communitycp.doctor.entity.Doctor;
import com.community.communitycp.doctor.mapper.DoctorMapper;
import com.community.communitycp.user.dto.*;
import com.community.communitycp.user.entity.User;
import com.community.communitycp.user.mapper.UserMapper;
import com.community.communitycp.user.service.UserService;
import com.community.communitycp.user.vo.LoginVO;
import com.community.communitycp.user.vo.UserVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Service
public class UserServiceImpl implements UserService {

    /**
     * 注册时间输出格式，与前端约定的 yyyy-MM-dd HH:mm:ss 保持一致
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMapper userMapper;
    private final DoctorMapper doctorMapper;
    private final JwtUtil JwtUtil;
    private final RedisService redisService;

    /**
     * Token 有效期（毫秒），与 JWT 一致
     */
    @Value("${community.jwt.expire}")
    private Long jwtExpire;

    public UserServiceImpl(UserMapper userMapper, DoctorMapper doctorMapper,
                           JwtUtil JwtUtil, RedisService redisService) {
        this.userMapper = userMapper;
        this.doctorMapper = doctorMapper;
        this.JwtUtil = JwtUtil;
        this.redisService = redisService;
    }

    @Override
    public Result register(RegisterDTO registerDTO) {

        //校验用户名是否已存在（包含已注销账号：唯一索引不区分 is_deleted，被占着就插不进去）
        if (userMapper.selectByUsernameIncludeDeleted(registerDTO.getUsername()) != null) {
            return Result.fail(ResultCode.USERNAME_EXISTS);
        }
        //校验手机号是否已注册（同上，包含已注销账号）
        if (userMapper.selectByPhoneIncludeDeleted(registerDTO.getPhone()) != null) {
            return Result.fail(ResultCode.PHONE_EXISTS);
        }

        //组装用户对象，密码加密存储。注册固定创建患者账号（role=1）
        User user = new User();
        BeanUtils.copyProperties(registerDTO, user);
        user.setRole(UserRoleConstant.PATIENT);
        user.setPassword(PasswordUtil.encode(registerDTO.getPassword()));
        user.setIsAuth(0);

        userMapper.insert(user);
        return Result.success();
    }

    @Override
    public Result<LoginVO> login(LoginDTO loginDTO) {
        //校验用户名是否存在
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, loginDTO.getUsername()));
        if (user == null) {
            return Result.fail(ResultCode.USER_NOT_FOUND);
        }
        //校验密码是否正确
        if (!PasswordUtil.matches(loginDTO.getPassword(), user.getPassword())) {
            return Result.fail(ResultCode.USERNAME_OR_PASSWORD_ERROR);
        }

        //生成JWT token
        String token = JwtUtil.generateToken(user.getId(), user.getRole());

        //单端登录：以 userId 为维度存 token，新登录直接覆盖旧值，旧设备 token 立即失效
        redisService.set(
                RedisKeyConstant.loginTokenKey(user.getId()),
                token,
                jwtExpire,
                TimeUnit.MILLISECONDS
        );

        LoginVO loginVO = new LoginVO();

        loginVO.setToken(token);
        loginVO.setUserId(user.getId());
        loginVO.setRole(user.getRole());

        return Result.success(loginVO);
    }

    @Override
    public Result logout() {
        // 从上下文取当前登录用户，删除其 Redis 中的有效 token
        Long userId = UserContext.getUserId();
        if (userId != null) {
            redisService.delete(RedisKeyConstant.loginTokenKey(userId));
        }
        return Result.success();
    }

    @Override
    public Result<UserVO> getUserInfo() {
        //1.从上下文获取当前登录用户ID
        Long userId = UserContext.getUserId();

        if (userId == null) {
            return Result.fail(ResultCode.PARAM_ERROR);
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.fail(ResultCode.USER_NOT_FOUND);
        }

        // 手写 set，不用 BeanUtils：
        // BeanUtils 按「名字 + 类型」匹配，createTime 是 LocalDateTime → String，类型不兼容会被静默跳过，
        // 结果是接口永远不返回注册时间，而且编译期、运行期都不会报任何错
        UserVO userVO = new UserVO();
        userVO.setUserId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setAvatar(user.getAvatar());
        userVO.setRole(user.getRole());
        userVO.setRoleName(roleName(user.getRole()));
        userVO.setIsAuth(user.getIsAuth());
        userVO.setCreateTime(user.getCreateTime() == null
                ? null : user.getCreateTime().format(DATE_TIME_FORMATTER));

        //真实姓名脱敏
        if (user.getRealName() != null && user.getRealName().length() > 0) {
            userVO.setRealName(user.getRealName().substring(0, 1) + "*");
        }

        //手机号脱敏
        String phone = user.getPhone();
        if (phone != null && phone.length() == 11) {

            phone = phone.substring(0, 3) + "****" + phone.substring(7);
        }
        userVO.setPhone(phone);

        //身份证号脱敏
        String idCard = user.getIdCard();
        if (idCard != null && idCard.length() == 18) {
            idCard = idCard.substring(0, 6) + "********" + idCard.substring(14);
        }
        userVO.setIdCard(idCard);

        return Result.success(userVO);
    }

    /**
     * 角色中文名：三种角色都要覆盖，不能用「不是患者就是医生」的二选一
     */
    private String roleName(Integer role) {
        if (role == null) {
            return null;
        }
        switch (role) {
            case UserRoleConstant.PATIENT:
                return "患者";
            case UserRoleConstant.DOCTOR:
                return "医生";
            case UserRoleConstant.ADMIN:
                return "管理员";
            default:
                return "未知角色";
        }
    }

    @Override
    public Result auth(AuthDTO authDTO) {
        //获取用户ID
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.fail(ResultCode.PARAM_ERROR);
        }
        //查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.fail(ResultCode.USER_NOT_FOUND);
        }

        //校验用户是否已认证
        if (Integer.valueOf(1).equals(user.getIsAuth())) {
            return Result.fail(ResultCode.USER_AUTHED);
        }

        //一张身份证只能实名一个账号（含已注销账号占用的号码，uk_id_card 不区分 is_deleted）
        User idCardOwner = userMapper.selectByIdCardIncludeDeleted(authDTO.getIdCard());
        if (idCardOwner != null && !idCardOwner.getId().equals(userId)) {
            return Result.fail(ResultCode.ID_CARD_EXISTS);
        }

        //实名存入数据库

        user.setIdCard(authDTO.getIdCard());
        user.setIsAuth(1);
        user.setRealName(authDTO.getRealName());
        try {
            userMapper.updateById(user);
        } catch (DuplicateKeyException e) {
            // 并发兜底：两个账号同时提交同一张身份证，先落库的赢，后到的撞唯一索引
            return Result.fail(ResultCode.ID_CARD_EXISTS);
        }

        // 实名会改变 realName，患者端医生详情/列表有缓存，必须失效，否则最长 12 分钟仍是旧值
        clearDoctorCacheIfNeeded(user);

        return Result.success();
    }

    @Override
    public Result updateProfile(UpProfileDTO upProfileDTO) {
        //获取用户ID
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.fail(ResultCode.PARAM_ERROR);
        }
        //查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.fail(ResultCode.USER_NOT_FOUND);
        }

        //校验手机号是否已存在（包含已注销账号：唯一索引不区分 is_deleted）
        if (upProfileDTO.getPhone() != null) {
            User existingUser = userMapper.selectByPhoneIncludeDeleted(upProfileDTO.getPhone());
            if (existingUser != null && !existingUser.getId().equals(userId)) {
                return Result.fail(ResultCode.PHONE_EXISTS);
            }
        }
        if (upProfileDTO.getAvatar() != null) {
            user.setAvatar(upProfileDTO.getAvatar());
        }
        if (upProfileDTO.getPhone() != null) {
            user.setPhone(upProfileDTO.getPhone());
        }
        userMapper.updateById(user);

        // 头像会展示在患者端医生详情/列表，缓存必须失效
        clearDoctorCacheIfNeeded(user);

        return Result.success();
    }

    /**
     * 用户信息（realName / avatar）被医生相关接口缓存，改动后要清掉，否则患者端最长 12 分钟看到旧数据
     */
    private void clearDoctorCacheIfNeeded(User user) {
        if (user.getRole() == null || user.getRole() != UserRoleConstant.DOCTOR) {
            return;
        }
        Doctor doctor = doctorMapper.selectOne(
                new LambdaQueryWrapper<Doctor>().eq(Doctor::getUserId, user.getId()));
        if (doctor == null) {
            return;
        }
        redisService.delete(RedisKeyConstant.doctorDetailKey(user.getId()));
        redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(doctor.getDeptId()));
    }

    @Override
    public Result updatePassword(UpPasswordDTO upPasswordDTO)   {
        //获取用户ID
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.fail(ResultCode.PARAM_ERROR);
        }
        //查询用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.fail(ResultCode.USER_NOT_FOUND);
        }
        //校验旧密码是否正确
        if (!PasswordUtil.matches(upPasswordDTO.getOldPassword(), user.getPassword())) {
            return Result.fail(ResultCode.OLD_PASSWORD_ERROR);
        }
        //校验新密码是否与确认密码一致
        if (!upPasswordDTO.getNewPassword().equals(upPasswordDTO.getConfirmPassword())) {
            return Result.fail(ResultCode.PASSWORD_NOT_MATCH);
        }
        //更新密码
        user.setPassword(PasswordUtil.encode(upPasswordDTO.getNewPassword()));
        userMapper.updateById(user);

        //更新成功后，删除 Redis 中的有效 token
        redisService.delete(RedisKeyConstant.loginTokenKey(userId));
        return Result.success();
    }
}
