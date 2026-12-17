/**
 * @Author: 弗
 * @Description:
 * @DateTime: 2026/6/29 10:19
 * @Component:
 **/
package com.wn.entity.chat.publicAndPrivateChat.vo;

import lombok.Data;
import java.util.List;

/**
 * 聊天分页统一返回结构体
 * 用于首次加载最新消息 / 滚动加载历史消息接口返回
 * records：分页消息列表（正序：旧消息在前，新消息在后，前端直接渲染）
 * hasMore：布尔值，true代表还有更早历史可以继续上拉加载
 */
@Data
public class ChatPageResp<T> {
    /** 当前分页消息数据 */
    private List<T> records;
    /** 是否存在更早历史记录 */
    private Boolean hasMore;
}
