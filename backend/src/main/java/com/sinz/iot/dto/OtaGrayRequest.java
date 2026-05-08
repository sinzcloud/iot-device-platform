package com.sinz.iot.dto;

import jakarta.validation.constraints.*;
import java.util.List;

/**
 * 指定设备灰度请求。用于手动挑选少量设备先升级。
 */
public record OtaGrayRequest(@NotNull Long packageId, @NotEmpty List<String> sns) {}
