package com.hmdp.ai;

import com.hmdp.audit.AuditLog;
import com.hmdp.entity.Shop;
import com.hmdp.entity.ShopReservation;
import com.hmdp.entity.Voucher;
import com.hmdp.mapper.ShopReservationMapper;
import com.hmdp.service.IShopService;
import com.hmdp.service.IVoucherService;
import com.hmdp.utils.RegexUtils;
import com.hmdp.utils.UserHolder;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class LocalLifeTools {

    private static final DateTimeFormatter RESERVATION_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IShopService shopService;
    private final IVoucherService voucherService;
    private final ShopReservationMapper reservationMapper;

    @Tool("按商家全称查询真实商家信息")
    public Shop findShopByName(@P(value = "商家全称", required = true) String shopName) {
        return shopService.query().eq("name", shopName).one();
    }

    @Tool("按商家全称查询当前可用优惠券")
    public List<Voucher> findVouchersByShopName(
            @P(value = "商家全称", required = true) String shopName) {
        Shop shop = findShopByName(shopName);
        if (shop == null) {
            throw new IllegalArgumentException("未找到该商家，请核对商家全称");
        }
        return voucherService.query()
                .eq("shop_id", shop.getId())
                .eq("status", 1)
                .list();
    }

    @Tool("为当前登录用户创建到店预约")
    @AuditLog("ai.reservation.create")
    public String createReservation(
            @P(value = "顾客姓名", required = true) String customerName,
            @P(value = "11位中国大陆手机号", required = true) String phone,
            @P(value = "商家全称", required = true) String shopName,
            @P(value = "预约时间，格式 yyyy-MM-dd HH:mm", required = true) String reserveTime) {
        if (UserHolder.getUser() == null) {
            throw new IllegalArgumentException("创建预约前必须登录");
        }
        if (customerName == null || customerName.trim().isEmpty() || RegexUtils.isPhoneInvalid(phone)) {
            throw new IllegalArgumentException("姓名或手机号格式不正确");
        }
        Shop shop = findShopByName(shopName);
        if (shop == null) {
            throw new IllegalArgumentException("未找到该商家，请核对商家全称");
        }

        LocalDateTime time;
        try {
            time = LocalDateTime.parse(reserveTime, RESERVATION_TIME);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("预约时间格式应为 yyyy-MM-dd HH:mm");
        }
        if (!time.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("预约时间必须晚于当前时间");
        }

        ShopReservation reservation = new ShopReservation()
                .setUserId(UserHolder.getUser().getId())
                .setShopId(shop.getId())
                .setCustomerName(customerName.trim())
                .setPhone(phone)
                .setReserveTime(time)
                .setStatus(1)
                .setCreateTime(LocalDateTime.now());
        reservationMapper.insert(reservation);
        return "预约成功，预约编号：" + reservation.getId();
    }

    @Tool("查询当前登录用户的到店预约")
    public List<ShopReservation> findMyReservations() {
        if (UserHolder.getUser() == null) {
            throw new IllegalArgumentException("查询预约前必须登录");
        }
        return reservationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ShopReservation>()
                        .eq("user_id", UserHolder.getUser().getId())
                        .orderByDesc("create_time")
                        .last("LIMIT 20")
        );
    }
}
