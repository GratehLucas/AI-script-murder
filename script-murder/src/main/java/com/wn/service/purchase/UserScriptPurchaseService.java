/**
 * @Author: 杜江
 * @Description:用户剧本购买记录 Service
 * @DateTime: 2026/7/2 10:59
 * @Component:
 **/
package com.wn.service.purchase;

import com.wn.entity.purchase.UserScriptPurchasePO;

import java.util.List;

public interface UserScriptPurchaseService {

    /**
     * 购买剧本
     * @param userId 用户ID
     * @param scriptId 剧本ID
     * @return 购买记录
     */
    UserScriptPurchasePO purchaseScript(Long userId, Long scriptId);

    /**
     * 检查用户是否已购买某个剧本
     * @param userId 用户ID
     * @param scriptId 剧本ID
     * @return 是否已购买
     */
    boolean hasPurchased(Long userId, Long scriptId);

    /**
     * 查询用户已购买的所有剧本ID
     * @param userId 用户ID
     * @return 已购买的剧本ID列表
     */
    List<Long> getPurchasedScriptIds(Long userId);

    /**
     * 查询用户已购买的所有剧本记录
     * @param userId 用户ID
     * @return 购买记录列表
     */
    List<UserScriptPurchasePO> getPurchasedList(Long userId);
}
