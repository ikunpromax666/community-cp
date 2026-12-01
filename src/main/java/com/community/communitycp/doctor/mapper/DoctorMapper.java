package com.community.communitycp.doctor.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.community.communitycp.doctor.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {

    /**
     * 新增一条评价后原子重算医生评分。
     * <p>
     * 必须一条 SQL 完成：先算 rating_avg（用的是旧 rating_count），
     * 再把 rating_count +1。MySQL 的 SET 从左到右执行，顺序不能反。
     *
     * @param userId 医生用户ID（doctor.user_id）
     * @param score  本次评分 1~5
     */
    @Update("UPDATE doctor SET " +
            "rating_avg = (rating_avg * rating_count + #{score}) / (rating_count + 1), " +
            "rating_count = rating_count + 1 " +
            "WHERE user_id = #{userId}")
    int updateRating(@Param("userId") Long userId, @Param("score") Integer score);

    /**
     * 管理端医生分页：科室筛选 + 关键词（用户名 / 真实姓名 / 手机号）。
     * <p>
     * 关键词条件落在 user 表上，必须在同一条 SQL 里过滤后再分页：
     * 如果先按 doctor 分页、再拿当前页去 user 表筛，命中条数和总数都会错。
     * <p>
     * 注意：@TableLogic 只对 MyBatis-Plus 自动生成的 SQL 生效，
     * 这里手写 SQL，doctor 和 user 的 is_deleted 都要自己补。
     */
    @Select("<script>" +
            "SELECT id, user_id, dept_id, title, specialty, consult_price, online_status, " +
            "consult_status, rating_avg, rating_count, create_time, update_time, is_deleted " +
            "FROM doctor WHERE is_deleted = 0 " +
            "<if test='deptId != null'>AND dept_id = #{deptId} </if>" +
            "<if test='keyword != null'>" +
            "AND user_id IN (" +
            "SELECT id FROM `user` WHERE is_deleted = 0 AND (" +
            "username LIKE CONCAT('%', #{keyword}, '%') " +
            "OR real_name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR phone LIKE CONCAT('%', #{keyword}, '%'))) " +
            "</if>" +
            "ORDER BY create_time DESC, id ASC" +
            "</script>")
    IPage<Doctor> selectAdminDoctorPage(IPage<Doctor> page,
                                        @Param("deptId") Long deptId,
                                        @Param("keyword") String keyword);
}
