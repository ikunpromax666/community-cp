package com.community.communitycp.order.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.community.communitycp.common.constant.OrderStatusConstant;
import com.community.communitycp.common.constant.PayStatusConstant;
import com.community.communitycp.common.constant.RedisKeyConstant;
import com.community.communitycp.common.redis.RedisService;
import com.community.communitycp.doctor.entity.Doctor;
import com.community.communitycp.doctor.mapper.DoctorMapper;
import com.community.communitycp.order.entity.ConsultationOrder;
import com.community.communitycp.order.entity.PaymentRecord;
import com.community.communitycp.order.mapper.ConsultationOrderMapper;
import com.community.communitycp.order.mapper.PaymentRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单超时关单定时任务
 * <p>
 * 三条规则（与设计文档 §11.1 一致）：
 * 1. 待支付 0 超 15 分钟 → 4 超时关闭，无退款
 * 2. 待接诊 1 超 10 分钟（按 pay_time）→ 6 拒诊/接诊超时关闭，全额退款
 * 3. 问诊中 2 超 24 小时（按 accept_time）→ 8 问诊超时关闭，全额退款，并释放医生
 * <p>
 * 并发安全：每条关单都是「WHERE order_status = 当前状态」的 CAS 更新，
 * 多实例同时跑只有第一个能把状态改掉，其余影响 0 行直接跳过。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    /**
     * 待支付超时时长（分钟）
     */
    private static final int PENDING_PAY_TIMEOUT_MINUTES = 15;

    /**
     * 待接诊超时时长（分钟）
     */
    private static final int PENDING_ACCEPT_TIMEOUT_MINUTES = 10;

    /**
     * 问诊超时时长（小时）
     */
    private static final int CONSULT_TIMEOUT_HOURS = 24;

    /**
     * 单轮每类最多处理条数：避免一次把积压订单全捞进内存
     * 没处理完的下一轮会继续扫，不会漏单
     */
    private static final int BATCH_LIMIT = 200;

    private final ConsultationOrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final DoctorMapper doctorMapper;
    private final RedisService redisService;
    private final TransactionTemplate transactionTemplate;

    /**
     * fixedDelay（上一轮结束后再等 60 秒）而不是 fixedRate：
     * fixedRate 在上一轮超时时会把任务排队堆积，fixedDelay 天然不会重叠
     */
    @Scheduled(initialDelay = 30_000, fixedDelay = 60_000)
    public void closeTimeoutOrders() {
        long start = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();

        int payClosed = closePendingPayOrders(now);
        int acceptClosed = closePendingAcceptOrders(now);
        int consultClosed = closeConsultTimeoutOrders(now);

        if (payClosed + acceptClosed + consultClosed > 0) {
            log.info("超时关单完成：待支付超时 {} 单，接诊超时 {} 单，问诊超时 {} 单，耗时 {} ms",
                    payClosed, acceptClosed, consultClosed, System.currentTimeMillis() - start);
        }
    }

    /**
     * 规则 1：待支付 0 → 4（未支付，不涉及退款）
     */
    private int closePendingPayOrders(LocalDateTime now) {
        List<ConsultationOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<ConsultationOrder>()
                        .select(ConsultationOrder::getId)
                        .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.PENDING_PAY)
                        .lt(ConsultationOrder::getCreateTime, now.minusMinutes(PENDING_PAY_TIMEOUT_MINUTES))
                        .orderByAsc(ConsultationOrder::getId)
                        .last("LIMIT " + BATCH_LIMIT));

        int closed = 0;
        for (ConsultationOrder order : orders) {
            try {
                Boolean ok = transactionTemplate.execute(status -> {
                    int rows = orderMapper.update(null, new LambdaUpdateWrapper<ConsultationOrder>()
                            .eq(ConsultationOrder::getId, order.getId())
                            .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.PENDING_PAY)
                            .set(ConsultationOrder::getOrderStatus, OrderStatusConstant.TIMEOUT_CLOSED)
                            .set(ConsultationOrder::getCloseTime, now));
                    return rows > 0;
                });
                if (Boolean.TRUE.equals(ok)) {
                    closed++;
                }
            } catch (Exception e) {
                log.error("待支付超时关单失败：orderId={}", order.getId(), e);
            }
        }
        return closed;
    }

    /**
     * 规则 2：待接诊 1 → 6，全额退款
     * <p>
     * 用 pay_time 判断：进入 1 的时刻就是支付成功时刻；
     * pay_time 为 null 的历史脏数据不会被命中（lt 对 null 不成立）
     */
    private int closePendingAcceptOrders(LocalDateTime now) {
        List<ConsultationOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<ConsultationOrder>()
                        .select(ConsultationOrder::getId)
                        .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.PENDING_ACCEPT)
                        .lt(ConsultationOrder::getPayTime, now.minusMinutes(PENDING_ACCEPT_TIMEOUT_MINUTES))
                        .orderByAsc(ConsultationOrder::getId)
                        .last("LIMIT " + BATCH_LIMIT));

        int closed = 0;
        for (ConsultationOrder order : orders) {
            try {
                Boolean ok = transactionTemplate.execute(status -> {
                    int rows = orderMapper.update(null, new LambdaUpdateWrapper<ConsultationOrder>()
                            .eq(ConsultationOrder::getId, order.getId())
                            .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.PENDING_ACCEPT)
                            .set(ConsultationOrder::getOrderStatus, OrderStatusConstant.REJECTED_CLOSED)
                            .set(ConsultationOrder::getCloseTime, now));
                    if (rows == 0) {
                        return false;
                    }
                    refund(order.getId(), now);
                    return true;
                });
                if (Boolean.TRUE.equals(ok)) {
                    closed++;
                }
            } catch (Exception e) {
                log.error("接诊超时关单失败：orderId={}", order.getId(), e);
            }
        }
        return closed;
    }

    /**
     * 规则 3：问诊中 2 → 8，全额退款 + 释放医生（consult_status 1→0）
     * <p>
     * 不释放医生的话，该医生会永久停在"问诊中"，再也接不了新单
     */
    private int closeConsultTimeoutOrders(LocalDateTime now) {
        List<ConsultationOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<ConsultationOrder>()
                        .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.IN_PROGRESS)
                        .lt(ConsultationOrder::getAcceptTime, now.minusHours(CONSULT_TIMEOUT_HOURS))
                        .orderByAsc(ConsultationOrder::getId)
                        .last("LIMIT " + BATCH_LIMIT));

        int closed = 0;
        for (ConsultationOrder order : orders) {
            try {
                Boolean ok = transactionTemplate.execute(status -> {
                    int rows = orderMapper.update(null, new LambdaUpdateWrapper<ConsultationOrder>()
                            .eq(ConsultationOrder::getId, order.getId())
                            .eq(ConsultationOrder::getOrderStatus, OrderStatusConstant.IN_PROGRESS)
                            .set(ConsultationOrder::getOrderStatus, OrderStatusConstant.CONSULT_TIMEOUT_CLOSED)
                            .set(ConsultationOrder::getCloseTime, now));
                    if (rows == 0) {
                        return false;
                    }
                    refund(order.getId(), now);
                    releaseDoctor(order.getDoctorId(), order.getDeptId());
                    return true;
                });
                if (Boolean.TRUE.equals(ok)) {
                    closed++;
                }
            } catch (Exception e) {
                log.error("问诊超时关单失败：orderId={}", order.getId(), e);
            }
        }
        return closed;
    }

    /**
     * 全额退款：只把「支付成功」的流水改成「已退款」
     * 没有支付流水或已退过款 → 影响 0 行，天然幂等
     */
    private void refund(Long orderId, LocalDateTime now) {
        paymentRecordMapper.update(null, new LambdaUpdateWrapper<PaymentRecord>()
                .eq(PaymentRecord::getOrderId, orderId)
                .eq(PaymentRecord::getPayStatus, PayStatusConstant.SUCCESS)
                .set(PaymentRecord::getPayStatus, PayStatusConstant.REFUNDED)
                .set(PaymentRecord::getRefundTime, now));
    }

    /**
     * 释放医生：问诊中(1) → 空闲(0)
     * <p>
     * 改完必须清缓存，否则患者端列表里这个医生还是"忙"，要等缓存过期才恢复
     */
    private void releaseDoctor(Long doctorId, Long deptId) {
        int rows = doctorMapper.update(null, new LambdaUpdateWrapper<Doctor>()
                .eq(Doctor::getUserId, doctorId)
                .eq(Doctor::getConsultStatus, 1)
                .set(Doctor::getConsultStatus, 0));
        if (rows > 0) {
            redisService.delete(RedisKeyConstant.doctorDetailKey(doctorId));
            if (deptId != null) {
                redisService.deleteByPrefix(RedisKeyConstant.doctorDeptPrefix(deptId));
            }
        }
    }
}