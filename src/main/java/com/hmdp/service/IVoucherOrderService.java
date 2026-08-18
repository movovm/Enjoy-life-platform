package com.hmdp.service;

import com.hmdp.dto.Result;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.message.SeckillOrderMessage;

import java.time.LocalDateTime;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
public interface IVoucherOrderService extends IService<VoucherOrder> {

    Result seckillVoucher(Long voucherId);

    void createVoucherOrder(SeckillOrderMessage message);

    void compensateSeckillQualification(SeckillOrderMessage message);

    Result queryOrder(Long orderId);

    Result payOrder(Long orderId);

    int closeExpiredOrders(LocalDateTime expireBefore, int batchSize);
}
