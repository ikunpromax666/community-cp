package com.community.communitycp.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.communitycp.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 按用户名查用户，**包含已逻辑删除的记录**。
     * <p>
     * 唯一索引 uk_username 建在裸列上，不区分 is_deleted：
     * 已注销账号仍然占着这个用户名，用 selectOne 查（会自动追加 is_deleted = 0）会误判"可用"，
     * 到 insert 时才撞唯一索引抛 DuplicateKeyException。
     *
     * @return 该用户名是否已被占用（含已注销），null 表示完全可用
     */
    @Select("SELECT id, username, phone, is_deleted FROM `user` WHERE username = #{username} LIMIT 1")
    User selectByUsernameIncludeDeleted(@Param("username") String username);

    /**
     * 按手机号查用户，**包含已逻辑删除的记录**，用途同上
     */
    @Select("SELECT id, username, phone, is_deleted FROM `user` WHERE phone = #{phone} LIMIT 1")
    User selectByPhoneIncludeDeleted(@Param("phone") String phone);

    /**
     * 按身份证号查用户，**包含已逻辑删除的记录**。
     * <p>
     * 一张身份证只能被一个账号实名，已注销账号同样占着这个号码（uk_id_card 不区分 is_deleted）。
     *
     * @return 该身份证号是否已被占用（含已注销），null 表示可用
     */
    @Select("SELECT id, username, id_card, is_deleted FROM `user` WHERE id_card = #{idCard} LIMIT 1")
    User selectByIdCardIncludeDeleted(@Param("idCard") String idCard);
}