-- Apply this file only when upgrading a database initialized by the original tutorial SQL.
ALTER TABLE `tb_user`
    ADD COLUMN `role` varchar(16) NOT NULL DEFAULT 'USER' COMMENT 'USER/MERCHANT/ADMIN' AFTER `icon`;

ALTER TABLE `tb_voucher_order`
    ADD UNIQUE INDEX `uk_user_voucher` (`user_id`, `voucher_id`),
    ADD INDEX `idx_status_create_time` (`status`, `create_time`);

CREATE TABLE IF NOT EXISTS `tb_shop_reservation` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) UNSIGNED NOT NULL,
  `shop_id` bigint(20) UNSIGNED NOT NULL,
  `customer_name` varchar(32) NOT NULL,
  `phone` varchar(11) NOT NULL,
  `reserve_time` datetime NOT NULL,
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1,
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_user_create_time` (`user_id`, `create_time`),
  INDEX `idx_shop_reserve_time` (`shop_id`, `reserve_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
