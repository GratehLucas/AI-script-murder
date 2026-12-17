/**
 * @Author: 杜江
 * @Description:用户剧本购买记录 Service 实现
 * @DateTime: 2026/7/2 11:00
 * @Component:
 **/
package com.wn.service.impl.purchase;

import com.wn.entity.purchase.UserScriptPurchasePO;
import com.wn.entity.script.ScriptPO;
import com.wn.entity.user.Userinfo;
import com.wn.mapper.auth.UserinfoMapper;
import com.wn.mapper.purchase.UserScriptPurchaseMapper;
import com.wn.mapper.script.ScriptMapper;
import com.wn.service.exception.BusinessException;
import com.wn.service.purchase.UserScriptPurchaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class UserScriptPurchaseServiceImpl implements UserScriptPurchaseService {

    @Autowired
    private UserScriptPurchaseMapper purchaseMapper;

    @Autowired
    private ScriptMapper scriptMapper;

    @Autowired
    private UserinfoMapper userinfoMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserScriptPurchasePO purchaseScript(Long userId, Long scriptId) {
        // 1. 校验用户是否存在
        Userinfo user = userinfoMapper.findById(userId).orElse(null);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 2. 校验剧本是否存在且已上架
        ScriptPO script = scriptMapper.findOneByScriptId(scriptId);
        if (script == null) {
            throw new BusinessException("剧本不存在");
        }
        if (script.getStatus() != 1) {
            throw new BusinessException("剧本未上架，无法购买");
        }

        // 3. 校验是否已购买
        boolean hasPurchased = hasPurchased(userId, scriptId);
        if (hasPurchased) {
            throw new BusinessException("您已购买过该剧本");
        }

        // 4. 校验余额是否足够
        BigDecimal price = script.getPrice();
        BigDecimal balance = user.getBalance();
        if (balance.compareTo(price) < 0) {
            throw new BusinessException("余额不足，请先充值");
        }

        // 5. 扣减用户余额
        user.setBalance(balance.subtract(price));
        userinfoMapper.save(user);

        // 6. 创建购买记录
        UserScriptPurchasePO purchase = new UserScriptPurchasePO();
        purchase.setUserId(userId);
        purchase.setScriptId(scriptId);
        purchase.setPrice(price);
        purchase.setStatus((byte) 1);
        purchaseMapper.save(purchase);

        log.info("用户购买剧本成功：userId={}, scriptId={}, price={}", userId, scriptId, price);

        return purchase;
    }

    @Override
    public boolean hasPurchased(Long userId, Long scriptId) {
        return purchaseMapper.existsByUserIdAndScriptIdAndStatus(userId, scriptId, (byte) 1);
    }

    @Override
    public List<Long> getPurchasedScriptIds(Long userId) {
        List<UserScriptPurchasePO> list = purchaseMapper.findByUserIdAndStatusOrderByPurchaseTimeDesc(userId, (byte) 1);
        return list.stream()
                .map(UserScriptPurchasePO::getScriptId)
                .collect(Collectors.toList());
    }

    @Override
    public List<UserScriptPurchasePO> getPurchasedList(Long userId) {
        return purchaseMapper.findByUserIdAndStatusOrderByPurchaseTimeDesc(userId, (byte) 1);
    }
}