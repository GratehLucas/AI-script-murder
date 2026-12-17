/**
 * @Author: 杜江
 * @Description: 用户剧本购买记录实体类
 * @DateTime: 2026/7/2 10:54
 * @Component:
 **/
package com.wn.entity.purchase;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "user_script_purchase")
@DynamicInsert
@DynamicUpdate
public class UserScriptPurchasePO {
    /**
     * 购买记录ID 自增主键
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;

    /**
     * 用户ID
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 剧本ID
     */
    @Column(name = "script_id", nullable = false)
    private Long scriptId;

    /**
     * 购买时的价格
     */
    @Column(name = "price", precision = 10, scale = 2, nullable = false)
    private BigDecimal price;

    /**
     * 购买时间
     */
    @Column(name = "purchase_time", updatable = false)
    private LocalDateTime purchaseTime;

    /**
     * 状态：1有效 0已退款
     */
    @Column(name = "status")
    private Byte status = 1;

    @PrePersist
    public void prePersist() {
        if (this.purchaseTime == null) {
            this.purchaseTime = LocalDateTime.now();
        }
    }
}
