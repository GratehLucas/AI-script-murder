/**
 * @Author: 杜江
 * @Description:用户剧本购买记录 Mapper
 * @DateTime: 2026/7/2 10:57
 * @Component:
 **/
package com.wn.mapper.purchase;

import com.wn.entity.purchase.UserScriptPurchasePO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserScriptPurchaseMapper extends JpaRepository<UserScriptPurchasePO, Long>, JpaSpecificationExecutor<UserScriptPurchasePO> {

    /**
     * 查询用户是否已购买某个剧本
     */
    Optional<UserScriptPurchasePO> findByUserIdAndScriptIdAndStatus(Long userId, Long scriptId, Byte status);

    /**
     * 查询用户已购买的所有剧本
     */
    List<UserScriptPurchasePO> findByUserIdAndStatusOrderByPurchaseTimeDesc(Long userId, Byte status);

    /**
     * 检查是否已购买
     */
    boolean existsByUserIdAndScriptIdAndStatus(Long userId, Long scriptId, Byte status);
}
