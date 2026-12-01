package com.community.communitycp.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.community.communitycp.order.entity.ConsultationOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface ConsultationOrderMapper extends BaseMapper<ConsultationOrder> {

    /**
     * 管理端订单分页：状态 / 患者姓名 / 医生姓名 / 下单时间区间。
     * <p>
     * 姓名条件落在 user 表上，必须在同一条 SQL 里先过滤再分页：
     * 如果先按订单分页、再拿当前页去 user 表筛，命中条数和 total 都会错。
     * <p>
     * 注意：@TableLogic 只对 MyBatis-Plus 自动生成的 SQL 生效，
     * 这里手写 SQL，consultation_order 和 user 的 is_deleted 都要自己补。
     *
     * @param startTime 含（>=）
     * @param endTime   不含（&lt;），由上层的「结束日期 + 1 天」算出
     */
    @Select("<script>" +
            "SELECT id, order_no, patient_id, doctor_id, dept_id, order_status, amount, " +
            "pay_time, accept_time, finish_time, close_time, create_time, update_time, is_deleted " +
            "FROM consultation_order WHERE is_deleted = 0 " +
            "<if test='status != null'>AND order_status = #{status} </if>" +
            "<if test='patientName != null'>" +
            "AND patient_id IN (SELECT id FROM `user` WHERE is_deleted = 0 " +
            "AND (real_name LIKE CONCAT('%', #{patientName}, '%') " +
            "OR username LIKE CONCAT('%', #{patientName}, '%'))) " +
            "</if>" +
            "<if test='doctorName != null'>" +
            "AND doctor_id IN (SELECT id FROM `user` WHERE is_deleted = 0 " +
            "AND (real_name LIKE CONCAT('%', #{doctorName}, '%') " +
            "OR username LIKE CONCAT('%', #{doctorName}, '%'))) " +
            "</if>" +
            "<if test='startTime != null'>AND create_time &gt;= #{startTime} </if>" +
            "<if test='endTime != null'>AND create_time &lt; #{endTime} </if>" +
            "ORDER BY create_time DESC, id ASC" +
            "</script>")
    IPage<ConsultationOrder> selectAdminOrderPage(IPage<ConsultationOrder> page,
                                                  @Param("status") Integer status,
                                                  @Param("patientName") String patientName,
                                                  @Param("doctorName") String doctorName,
                                                  @Param("startTime") LocalDateTime startTime,
                                                  @Param("endTime") LocalDateTime endTime);
}