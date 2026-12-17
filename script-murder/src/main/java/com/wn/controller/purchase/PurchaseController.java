/**
 * @Author: 杜江
 * @Description:用户剧本购买 Controller
 * @DateTime: 2026/7/2 11:02
 * @Component:
 **/
package com.wn.controller.purchase;

import com.wn.controller.purchase.dto.BuyScriptDTO;
import com.wn.entity.R;
import com.wn.entity.purchase.UserScriptPurchasePO;
import com.wn.service.purchase.UserScriptPurchaseService;
import com.wn.utils.content.UserContent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/script")
@RequiredArgsConstructor
@Slf4j
public class PurchaseController {

    private final UserScriptPurchaseService purchaseService;

    /**
     * 购买剧本
     * POST /script/buy
     */
    @PostMapping("/buy")
    public R buyScript(@RequestBody BuyScriptDTO dto) {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) {
            return new R(401, "请先登录");
        }

        if (dto.getScriptId() == null) {
            return new R(400, "剧本ID不能为空");
        }

        log.info("用户购买剧本：userId={}, scriptId={}", userId, dto.getScriptId());

        UserScriptPurchasePO purchase = purchaseService.purchaseScript(userId, dto.getScriptId());
        return new R(purchase);
    }

    /**
     * 检查是否已购买
     * GET /script/check-ownership/{scriptId}
     */
    @GetMapping("/check-ownership/{scriptId}")
    public R checkOwnership(@PathVariable Long scriptId) {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) {
            return new R(401, "请先登录");
        }

        boolean owned = purchaseService.hasPurchased(userId, scriptId);
        return new R(owned);
    }

    /**
     * 获取我已购买的剧本ID列表
     * GET /script/purchased/ids
     */
    @GetMapping("/purchased/ids")
    public R getPurchasedIds() {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) {
            return new R(401, "请先登录");
        }

        List<Long> scriptIds = purchaseService.getPurchasedScriptIds(userId);
        return new R(scriptIds);
    }

    /**
     * 获取我已购买的剧本列表（购买记录）
     * GET /script/purchased/list
     */
    @GetMapping("/purchased/list")
    public R getPurchasedList() {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) {
            return new R(401, "请先登录");
        }

        List<UserScriptPurchasePO> list = purchaseService.getPurchasedList(userId);
        return new R(list);
    }
}
