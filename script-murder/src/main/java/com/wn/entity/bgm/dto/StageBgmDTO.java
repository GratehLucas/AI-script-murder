package com.wn.entity.bgm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 分幕BGM数据传输对象
 */
@Data
public class StageBgmDTO {
    @NotNull(message = "剧本ID不能为空")
    private Long scriptId;

    @NotNull(message = "分幕ID不能为空")
    private Long stageId;

    @NotBlank(message = "BGM名称不能为空")
    private String bgmName;

    // 排序，默认0
    private Integer sortOrder = 0;
}
